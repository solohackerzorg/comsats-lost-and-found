package com.comsats.lostandfound.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Input checking shared by every form in the application. */
public final class Validators {

    public static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private Validators() {
    }

    public static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    /** Accepts Pakistani mobile numbers such as 0300-1234567 or +92 300 1234567. */
    public static boolean isValidPhone(String phone) {
        if (isBlank(phone)) {
            return false;
        }
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.startsWith("92") && digits.length() == 12) {
            digits = "0" + digits.substring(2);
        }
        // Mobile numbers are 11 digits (03xx...); campus landlines are 10.
        return (digits.length() == 11 && digits.startsWith("03"))
                || (digits.length() == 10 && digits.startsWith("0"));
    }

    public static boolean isValidEmail(String email) {
        if (isBlank(email)) {
            return false;
        }
        String value = email.trim();
        int at = value.indexOf('@');
        int dot = value.lastIndexOf('.');
        return at > 0 && dot > at + 1 && dot < value.length() - 1 && !value.contains(" ");
    }

    /**
     * COMSATS registration numbers look like SP21-BCS-001 or FA22-BSE-045.
     * The check stays a little flexible so staff IDs also pass.
     */
    public static boolean isValidRegistrationNo(String registrationNo) {
        if (isBlank(registrationNo)) {
            return false;
        }
        String value = registrationNo.trim().toUpperCase();
        return value.matches("[A-Z]{2}[0-9]{2}-[A-Z]{2,4}-[0-9]{3}")
                || value.matches("[A-Z0-9-]{4,20}");
    }

    /** Parses yyyy-MM-dd and rejects future dates. Returns null when invalid. */
    public static LocalDate parsePastOrToday(String text) {
        if (isBlank(text)) {
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(text.trim(), DATE_FORMAT);
            return date.isAfter(LocalDate.now()) ? null : date;
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    public static String clean(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ");
    }
}
