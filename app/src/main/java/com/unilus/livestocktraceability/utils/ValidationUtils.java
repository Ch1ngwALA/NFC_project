package com.unilus.livestocktraceability.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ValidationUtils {

    /**
     * Validate Zambian phone number format: +260XXXXXXXXX or 0XXXXXXXXX
     */
    public static boolean isValidPhoneNumber(String phone) {
        String pattern = "^(\\+260|0)[7-9]\\d{8}$";
        return phone != null && phone.matches(pattern);
    }

    /**
     * Validate ISO date format (yyyy-MM-dd) and ensure not in the future
     */
    public static boolean isValidDate(String date) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            sdf.setLenient(false);
            Date parsedDate = sdf.parse(date);
            return parsedDate != null && !parsedDate.after(new Date());
        } catch (ParseException e) {
            return false;
        }
    }

    /**
     * Validate UUID v4 format
     */
    public static boolean isValidAnimalId(String animalId) {
        String pattern = "^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$";
        return animalId != null && animalId.toLowerCase().matches(pattern);
    }

    /**
     * Remove potentially dangerous characters from input
     */
    public static String sanitizeInput(String input) {
        if (input == null)
            return "";
        return input.replaceAll("[<>\"']", "").trim();
    }

    /**
     * Check that a required string field is non-null and non-empty
     */
    public static boolean isNotEmpty(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
