package com.bengkel.inventory.desktop.util;

import java.security.SecureRandom;
import java.util.HexFormat;

public final class TransactionReference {
    private static final SecureRandom RANDOM = new SecureRandom();

    private TransactionReference() { }

    public static String next() {
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
