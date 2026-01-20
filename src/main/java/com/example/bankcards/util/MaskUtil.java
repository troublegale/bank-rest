package com.example.bankcards.util;

import java.util.UUID;

public class MaskUtil {

    public static String maskEmail(String email) {
        if (email == null || email.isBlank()) return "<empty>";
        int at = email.indexOf('@');
        if (at <= 0) return "***";

        String local = email.substring(0, at);
        String domain = email.substring(at + 1);

        String localMasked = local.length() <= 2
                ? local.charAt(0) + "***"
                : local.substring(0, 2) + "***";

        int dot = domain.lastIndexOf('.');
        String domainMasked = (dot > 1)
                ? domain.charAt(0) + "***" + domain.substring(dot)
                : domain.charAt(0) + "***";

        return localMasked + "@" + domainMasked;
    }

    public static String maskToken(String token) {
        if (token == null || token.isBlank()) return "<empty>";
        String t = token.trim();
        return (t.length() >= 8) ? (t.substring(0, 8) + "…") : "***";
    }

    public static String maskToken(UUID token) {
        return token == null ? "<null>" : maskToken(token.toString());
    }

    public static String last4FromNumber(String number) {
        if (number == null) return null;
        String n = number.replaceAll("\\s+", "");
        if (n.length() < 4) return "****";
        return n.substring(n.length() - 4);
    }

}
