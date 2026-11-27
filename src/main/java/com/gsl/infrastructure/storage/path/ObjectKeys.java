package com.gsl.infrastructure.storage.path;

import com.gsl.infrastructure.storage.result.StorageException;
import com.gsl.infrastructure.storage.result.StorageValidationStatus;

/**
 * Safety rules for a cloud object key. Keys use '/' on every host (never {@code java.nio.file.Path}, which applies OS semantics); empty segments,
 * '.' and '..' segments, a leading separator, backslashes and control characters are rejected rather than silently normalised, because normalising
 * would change which object is being checked.
 */
public final class ObjectKeys {

    public static final int MAX_LENGTH = 1024;

    private ObjectKeys() {}

    /** @return the key unchanged when valid. @throws StorageException.Configuration with PATH_MISMATCH-class wording when malformed. */
    public static String validate(String key) {
        if (key == null || key.isBlank()) throw bad("the object key is empty");
        if (key.length() > MAX_LENGTH) throw bad("the object key is longer than " + MAX_LENGTH + " characters");
        if (key.startsWith("/")) throw bad("the object key starts with a separator");
        if (key.indexOf('\\') >= 0) throw bad("the object key contains a backslash");
        for (int i = 0; i < key.length(); i++) {
            if (Character.isISOControl(key.charAt(i))) throw bad("the object key contains a control character");
        }
        for (String segment : key.split("/", -1)) {
            if (segment.isEmpty()) throw bad("the object key has an empty segment");
            if (segment.equals(".") || segment.equals("..")) throw bad("the object key has a '" + segment + "' segment");
        }
        return key;
    }

    private static StorageException bad(String why) {
        return new StorageException.Configuration(StorageValidationStatus.CONFIGURATION_ERROR, "[Storage] " + why);
    }
}
