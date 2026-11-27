package com.gsl.database.reservation;

import com.gsl.utils.Log;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The cross-process half of the data claims: what two JVMs (a UI run and an API run, or two API runs) must not both take, kept as files in a shared
 * folder under the project ({@code target/claims/<env>/...}, derived from the working directory - never a hardcoded path).
 *
 * <p>A claim is one file created atomically ({@code CREATE_NEW}); its content records the owning JVM (pid + process start time, so a reused pid is not
 * mistaken for the owner), the owner label and the time. A claim whose owner JVM is gone, or that is older than the TTL, is stale and is taken over.
 * Amount ceilings (reference-site pending amounts) are one small file per key with a line per JVM, read-modified-written under an OS file lock.
 *
 * <p>Fail-open: any I/O problem is logged and the caller continues with its in-memory claims only, so a file-system hiccup never fails a test.
 * Switches (system properties): {@code claims.crossprocess.enabled} (default true), {@code claims.ttl.minutes} (default 60), {@code claims.dir} (override).
 */
public final class FileClaimStore {

    private static final String JVM_ID = ProcessHandle.current().pid() + "@" + startOf(ProcessHandle.current());

    private FileClaimStore() {}

    public static boolean enabled() {
        return !"false".equalsIgnoreCase(System.getProperty("claims.crossprocess.enabled", "true"));
    }

    static long ttlMillis() {
        try {
            return Long.parseLong(System.getProperty("claims.ttl.minutes", "60")) * 60_000L;
        } catch (NumberFormatException e) {
            return 60 * 60_000L;
        }
    }

    /** {@code <working dir>/target/claims/<env>} unless {@code claims.dir} overrides it. */
    static Path root() {
        String override = System.getProperty("claims.dir");
        if (override != null && !override.isBlank()) return Path.of(override);
        String env = System.getProperty("env", "default");
        return Path.of(System.getProperty("user.dir")).resolve("target").resolve("claims").resolve(env.replaceAll("[^A-Za-z0-9._-]", "_"));
    }

    /** This JVM's identity as written into claim files. */
    public static String jvmId() {
        return JVM_ID;
    }

    // ---------------------------------------------------------------- exclusive claims

    /** Takes the claim {@code ns/key} for this JVM; false when another live JVM holds it. Re-acquiring a claim this JVM already holds returns false (as the in-memory layer does). */
    public static boolean tryAcquire(String ns, String key, String owner) {
        if (!enabled()) return true;
        Path file = fileFor(ns, key);
        try {
            Files.createDirectories(file.getParent());
            for (int attempt = 0; attempt < 2; attempt++) {
                try {
                    Files.writeString(file, content(owner, key), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                    return true;
                } catch (FileAlreadyExistsException held) {
                    if (attempt == 0 && isStale(file)) {
                        Log.warn("[FileClaims] taking over stale claim {}/{}", ns, key);
                        Files.deleteIfExists(file);
                        continue;
                    }
                    return false;
                }
            }
            return false;
        } catch (IOException | RuntimeException e) {
            Log.warn("[FileClaims] cannot use the claim store ({}); continuing with in-memory claims only for {}/{}", e.getMessage(), ns, key);
            return true;
        }
    }

    /** Releases {@code ns/key} if this JVM owns it; a claim of another JVM is left alone. */
    public static void release(String ns, String key) {
        if (!enabled()) return;
        Path file = fileFor(ns, key);
        try {
            Optional<String> owner = ownerJvm(file);
            if (owner.isPresent() && owner.get().equals(JVM_ID)) Files.deleteIfExists(file);
        } catch (IOException | RuntimeException e) {
            Log.warn("[FileClaims] cannot release {}/{}: {}", ns, key, e.getMessage());
        }
    }

    /** True when some other live JVM holds {@code ns/key} (this JVM's own claims do not count). */
    public static boolean heldByOtherJvm(String ns, String key) {
        if (!enabled()) return false;
        Path file = fileFor(ns, key);
        if (!Files.exists(file) || isStale(file)) return false;
        return ownerJvm(file).map(o -> !o.equals(JVM_ID)).orElse(false);
    }

    /** Deletes every claim of this environment whose owner JVM is gone or whose TTL has passed. Called at suite start. */
    public static int sweepStale() {
        if (!enabled()) return 0;
        Path root = root();
        if (!Files.isDirectory(root)) return 0;
        int removed = 0;
        try (java.util.stream.Stream<Path> all = Files.walk(root)) {
            for (Path p : (Iterable<Path>) all.filter(Files::isRegularFile)::iterator) {
                if (isStale(p)) {
                    try {
                        Files.deleteIfExists(p);
                        removed++;
                    } catch (IOException ignored) {
                        // another JVM removed it first
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            Log.warn("[FileClaims] sweep failed: {}", e.getMessage());
        }
        if (removed > 0) Log.info("[FileClaims] swept {} stale claim file(s) under {}", removed, root);
        return removed;
    }

    /** Deletes every claim file owned by this JVM (test cleanup / JVM end). */
    public static void releaseAllOwnedByThisJvm() {
        if (!enabled()) return;
        Path root = root();
        if (!Files.isDirectory(root)) return;
        try (java.util.stream.Stream<Path> all = Files.walk(root)) {
            for (Path p : (Iterable<Path>) all.filter(Files::isRegularFile)::iterator) {
                if (ownerJvm(p).map(JVM_ID::equals).orElse(false)) {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                        // best effort
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            Log.warn("[FileClaims] release-all failed: {}", e.getMessage());
        }
    }

    // ---------------------------------------------------------------- amount ceilings

    /**
     * Reserves {@code amount} against {@code ceiling} for {@code key} across JVMs: the sum over all live JVMs' lines plus {@code amount} must stay
     * at or below {@code ceiling}. Returns false when it would not.
     */
    public static boolean reserveAmount(String key, BigDecimal amount, BigDecimal ceiling) {
        if (!enabled()) return true;
        Path file = amountFile(key);
        try {
            Files.createDirectories(file.getParent());
            try (FileChannel ch = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE);
                 FileLock ignored = ch.lock()) {
                List<String[]> lines = readAmountLines(ch);
                BigDecimal others = BigDecimal.ZERO;
                BigDecimal mine = BigDecimal.ZERO;
                List<String[]> kept = new ArrayList<>();
                for (String[] l : lines) {
                    if (l[0].equals(JVM_ID)) {
                        mine = new BigDecimal(l[1]);
                    } else if (alive(l[0])) {
                        others = others.add(new BigDecimal(l[1]));
                        kept.add(l);
                    }
                }
                if (others.add(mine).add(amount).compareTo(ceiling) > 0) return false;
                kept.add(new String[]{JVM_ID, mine.add(amount).toPlainString()});
                writeAmountLines(ch, kept);
                return true;
            }
        } catch (IOException | RuntimeException e) {
            Log.warn("[FileClaims] cannot use the amount store ({}); continuing with the in-memory ceiling for {}", e.getMessage(), key);
            return true;
        }
    }

    /** Returns {@code amount} (previously reserved by this JVM) for {@code key}. */
    public static void releaseAmount(String key, BigDecimal amount) {
        if (!enabled()) return;
        Path file = amountFile(key);
        if (!Files.exists(file)) return;
        try (FileChannel ch = FileChannel.open(file, StandardOpenOption.READ, StandardOpenOption.WRITE);
             FileLock ignored = ch.lock()) {
            List<String[]> kept = new ArrayList<>();
            for (String[] l : readAmountLines(ch)) {
                if (l[0].equals(JVM_ID)) {
                    BigDecimal left = new BigDecimal(l[1]).subtract(amount).max(BigDecimal.ZERO);
                    if (left.signum() > 0) kept.add(new String[]{JVM_ID, left.toPlainString()});
                } else if (alive(l[0])) {
                    kept.add(l);
                }
            }
            writeAmountLines(ch, kept);
        } catch (IOException | RuntimeException e) {
            Log.warn("[FileClaims] cannot release amount for {}: {}", key, e.getMessage());
        }
    }

    /** Deletes this JVM's claim files of one namespace (unit-test cleanup). */
    public static void releaseNamespaceOwnedByThisJvm(String ns) {
        if (!enabled()) return;
        Path dir = root().resolve(ns);
        if (!Files.isDirectory(dir)) return;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.claim")) {
            for (Path p : ds) {
                if (ownerJvm(p).map(JVM_ID::equals).orElse(false)) Files.deleteIfExists(p);
            }
        } catch (IOException | RuntimeException e) {
            Log.warn("[FileClaims] release of namespace {} failed: {}", ns, e.getMessage());
        }
    }

    // ---------------------------------------------------------------- internals

    static Path fileFor(String ns, String key) {
        String safe = key.replaceAll("[^A-Za-z0-9._-]", "_");
        if (safe.length() > 60) safe = safe.substring(0, 60);
        return root().resolve(ns).resolve(safe + "-" + hash(key) + ".claim");
    }

    /** Amount ceilings live in their own {@code .amt} files, so claim sweeping never mistakes them for exclusive claims. */
    static Path amountFile(String key) {
        String safe = key.replaceAll("[^A-Za-z0-9._-]", "_");
        if (safe.length() > 60) safe = safe.substring(0, 60);
        return root().resolve("REFSITE").resolve(safe + "-" + hash(key) + ".amt");
    }

    private static String content(String owner, String key) {
        return "jvm=" + JVM_ID + "\nowner=" + owner + "\ntime=" + Instant.now().toEpochMilli() + "\nkey=" + key + "\n";
    }

    private static Optional<String> ownerJvm(Path file) {
        return field(file, "jvm");
    }

    private static Optional<String> field(Path file, String name) {
        try {
            for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (l.startsWith(name + "=")) return Optional.of(l.substring(name.length() + 1));
            }
        } catch (IOException | RuntimeException ignored) {
            // unreadable (being written or removed): treated as unknown
        }
        return Optional.empty();
    }

    static boolean isStale(Path file) {
        try {
            if (file.getFileName().toString().endsWith(".claim")) {
                Optional<String> jvm = ownerJvm(file);
                if (jvm.isPresent() && !alive(jvm.get())) return true;
                long time = field(file, "time").map(Long::parseLong).orElse(Files.getLastModifiedTime(file).toMillis());
                return System.currentTimeMillis() - time > ttlMillis();
            }
            return false;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** True when the JVM named {@code pid@startMillis} is still running (the start time guards against a reused pid). */
    static boolean alive(String jvmId) {
        if (jvmId.equals(JVM_ID)) return true;
        try {
            int at = jvmId.indexOf('@');
            long pid = Long.parseLong(jvmId.substring(0, at));
            String start = jvmId.substring(at + 1);
            Optional<ProcessHandle> ph = ProcessHandle.of(pid);
            return ph.isPresent() && ph.get().isAlive() && startOf(ph.get()).equals(start);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static String startOf(ProcessHandle h) {
        return h.info().startInstant().map(i -> String.valueOf(i.toEpochMilli())).orElse("0");
    }

    private static String hash(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-1").digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 5; i++) sb.append(String.format("%02x", d[i]));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            return Integer.toHexString(s.hashCode());
        }
    }

    private static List<String[]> readAmountLines(FileChannel ch) throws IOException {
        ch.position(0);
        java.nio.ByteBuffer buf = java.nio.ByteBuffer.allocate((int) Math.max(ch.size(), 0));
        while (buf.hasRemaining() && ch.read(buf) > 0) { /* fill */ }
        String text = new String(buf.array(), StandardCharsets.UTF_8);
        List<String[]> out = new ArrayList<>();
        for (String l : text.split("\n")) {
            int bar = l.lastIndexOf('|');
            if (bar > 0) out.add(new String[]{l.substring(0, bar), l.substring(bar + 1).trim()});
        }
        return out;
    }

    private static void writeAmountLines(FileChannel ch, List<String[]> lines) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (String[] l : lines) sb.append(l[0]).append('|').append(l[1]).append('\n');
        ch.truncate(0);
        ch.position(0);
        ch.write(java.nio.ByteBuffer.wrap(sb.toString().getBytes(StandardCharsets.UTF_8)));
        ch.force(false);
    }

    /** Lists the live claims of one namespace (for the report's "Reserved data" table). */
    public static List<String> listClaims(String ns) {
        List<String> out = new ArrayList<>();
        Path dir = root().resolve(ns);
        if (!enabled() || !Files.isDirectory(dir)) return out;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.claim")) {
            for (Path p : ds) {
                if (!isStale(p)) out.add(field(p, "key").orElse(p.getFileName().toString()) + " (" + field(p, "owner").orElse("?") + ")");
            }
        } catch (IOException | RuntimeException ignored) {
            // listing is informational only
        }
        return out;
    }
}
