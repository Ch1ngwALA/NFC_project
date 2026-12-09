package com.unilus.livestocktraceability.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ValidationUtilsTest {
    @Test
    public void zambianPhoneNumbers() {
        assertTrue(ValidationUtils.isValidPhoneNumber("0977123456"));
        assertTrue(ValidationUtils.isValidPhoneNumber("+260977123456"));
        assertFalse(ValidationUtils.isValidPhoneNumber("12345"));
        assertFalse(ValidationUtils.isValidPhoneNumber(null));
    }

    @Test
    public void sanitizeStripsMarkupCharacters() {
        assertEquals("Bessies cow", ValidationUtils.sanitizeInput("  Bessie's <cow>\" "));
        assertEquals("", ValidationUtils.sanitizeInput(null));
    }
}
