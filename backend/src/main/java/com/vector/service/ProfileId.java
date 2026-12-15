package com.vector.service;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Identifies a stored student profile. Always exactly 32 lowercase hex
 * characters, so it can never contain path separators, dots or other
 * characters that could escape the storage folder.
 *
 * <p>PROTOTYPE ONLY: anyone who knows an id can read and change that profile.
 * There is no login. Do not deploy publicly without real authentication.
 */
public record ProfileId(String value) {
    private static final Pattern FORMAT = Pattern.compile("[0-9a-f]{32}");
    private static final SecureRandom RANDOM = new SecureRandom();

    public ProfileId {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new ValidationException("invalid_profile_id", "Profile id must be 32 lowercase hexadecimal characters");
        }
    }

    public static ProfileId parse(String text) {
        return new ProfileId(text);
    }

    public static ProfileId random() {
        byte[] b = new byte[16];
        RANDOM.nextBytes(b);
        return new ProfileId(HexFormat.of().formatHex(b));
    }

    @Override
    public String toString() {
        return value;
    }
}
