package com.busgo.common.util;

import java.util.regex.Pattern;

public class PhoneNumberUtil {

    private static final Pattern NIGERIA_PATTERN =
        Pattern.compile("^(\\+234|0)[789][01]\\d{8}$");

    public static String normalize(String phone) {
        if (phone == null) return null;
        String cleaned = phone.replaceAll("[\\s\\-()]", "");
        if (cleaned.startsWith("0"))
            return "+234" + cleaned.substring(1);
        if (cleaned.startsWith("234") && !cleaned.startsWith("+234"))
            return "+" + cleaned;
        return cleaned;
    }

    public static boolean isValid(String phone) {
        return NIGERIA_PATTERN.matcher(normalize(phone)).matches();
    }

    public static String toInternational(String phone) { return normalize(phone); }

    public static String mask(String phone) {
        if (phone == null || phone.length() < 7) return "****";
        return phone.substring(0, 6) + "****" + phone.substring(phone.length() - 3);
    }
}
