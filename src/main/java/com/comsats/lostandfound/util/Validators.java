package com.comsats.lostandfound.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Input checking shared by every form in the application. */
public final class Validators {

    // STRICT so impossible dates such as 2026-02-31 are rejected instead of
    // being quietly moved to 28 February; uuuu is the strict-mode year.
    public static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter
            .ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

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
        String text = phone.trim();
        if (!text.matches("[+0-9][0-9\\s()\\-]*")) {
            return false; // digits and separators only, no letters
        }
        String digits = text.replaceAll("[^0-9]", "");
        if (digits.startsWith("92") && digits.length() == 12) {
            digits = "0" + digits.substring(2);
        }
        // Mobile numbers are 11 digits (03xx...); campus landlines are 10.
        // A 10-digit number starting 03 is a mobile missing a digit.
        return (digits.length() == 11 && digits.startsWith("03"))
                || (digits.length() == 10 && digits.startsWith("0")
                        && !digits.startsWith("03"));
    }

    public static boolean isValidEmail(String email) {
        if (isBlank(email)) {
            return false;
        }
        String value = email.trim();
        return value.matches("[A-Za-z0-9_%+-]+(\\.[A-Za-z0-9_%+-]+)*"
                + "@[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?"
                + "(\\.[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)*\\.[A-Za-z]{2,}");
    }

    /**
     * COMSATS registration numbers look like SP21-BCS-001 or FA22-BSE-045.
     * Staff IDs in the sample data look like STAFF-009. Anything else is
     * rejected, so a random word can no longer pass as a registration no.
     */
    public static boolean isValidRegistrationNo(String registrationNo) {
        if (isBlank(registrationNo)) {
            return false;
        }
        String value = registrationNo.trim().toUpperCase();
        return value.matches("[A-Z]{2}[0-9]{2}-[A-Z]{2,4}-[0-9]{3}")
                || value.matches("STAFF-[0-9]{3}");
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
