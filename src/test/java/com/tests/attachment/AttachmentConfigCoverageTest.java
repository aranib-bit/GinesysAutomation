package com.tests.attachment;

import com.gsl.config.AttachmentConfig;
import org.aeonbits.owner.Config;
import org.testng.annotations.Test;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.testng.Assert.assertTrue;

/**
 * Anti-miss guard for the simulation engine's configuration: every setting of the design document ("ERP Attachment Simulation Engine") must map to an
 * Owner key with a default in {@code attachment.properties}, and every Owner key must be documented there. A setting that is only in the design is
 * listed in {@link #NOT_BUILT_YET} with the phase that delivers it; the list shrinks to empty by Phase 4.
 */
public class AttachmentConfigCoverageTest {

    /** Design key (YAML name) -> Owner key. */
    private static final String[][] DESIGN = {
            {"attachment.scanner.enabled", "attachment.scan.enabled"},
            {"attachment.watermark.enabled", "attachment.watermark.enabled"},
            {"attachment.randomRotation.max", "attachment.scan.rotation.max.degrees"},
            {"attachment.blur.enabled", "attachment.scan.blur.enabled"},
            {"attachment.jpegCompression.quality", "attachment.scan.jpeg.quality"},
            {"(prose) QR code", "attachment.qr.enabled"},
            {"(prose) document type", "attachment.doctype"},
            {"(prose) file format", "attachment.file.format"},
            {"(prose) random seed", "attachment.random.seed"},
            {"(prose) barcode", "attachment.barcode.enabled"},
            {"(prose) noise", "attachment.scan.noise.enabled"},
            {"(prose) shadow", "attachment.scan.shadow.enabled"},
            {"(prose) crop", "attachment.scan.crop.enabled"},
            {"(prose) paper texture", "attachment.scan.texture.enabled"},
            {"(prose) render dpi", "attachment.render.dpi"},
            {"(prose) logo", "attachment.logo.enabled"},
            {"(prose) signature", "attachment.signature.enabled"},
            {"(prose) page size", "attachment.page.size"},
    };

    /** Settings named in the plan but delivered in a later phase (none left: Phase 4 delivered logo, signature and page size). */
    private static final Set<String> NOT_BUILT_YET = Set.of();

    private static List<String> ownerKeys() {
        List<String> keys = new ArrayList<>();
        for (Method m : AttachmentConfig.class.getDeclaredMethods()) {
            Config.Key k = m.getAnnotation(Config.Key.class);
            if (k != null) keys.add(k.value());
        }
        return keys;
    }

    private static String properties() throws IOException {
        return Files.readString(Path.of("src/test/resources/config/attachment.properties"));
    }

    @Test
    public void everyDesignSettingMapsToAnOwnerKeyOrIsScheduledForALaterPhase() {
        List<String> owner = ownerKeys();
        for (String[] pair : DESIGN) {
            assertTrue(owner.contains(pair[1]) || NOT_BUILT_YET.contains(pair[1]),
                    "Design setting " + pair[0] + " has no Owner key " + pair[1] + " and is not scheduled in NOT_BUILT_YET");
        }
    }

    @Test
    public void everyOwnerKeyIsDocumentedInThePropertiesFile() throws IOException {
        String props = properties();
        for (String key : ownerKeys()) {
            assertTrue(props.contains(key + "="), "attachment.properties has no line for " + key);
        }
    }
}
