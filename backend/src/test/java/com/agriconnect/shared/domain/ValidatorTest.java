package com.agriconnect.shared.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ValidatorTest {

    @Test
    void allFieldErrorsAreReportedTogether() {
        Validator validator = new Validator()
                .required("name", "", "Name")
                .email("email", "not-an-email")
                .mobile("mobile", "12345");

        ValidationException ex = assertThrows(ValidationException.class, validator::throwIfInvalid);

        List<String> fields = ex.fieldErrors().stream().map(FieldError::field).toList();
        assertEquals(List.of("name", "email", "mobile"), fields);
    }

    @Test
    void aValidTenDigitIndianMobileNumberPasses() {
        assertTrue(new Validator().mobile("mobile", "9876543210").errors().isEmpty());
    }

    @Test
    void optionalFieldsAreOnlyFormatCheckedWhenPresent() {
        assertTrue(new Validator().email("email", null).mobile("mobile", " ").errors().isEmpty());
    }

    @Test
    void pageSizeAboveTheMaximumIsRejected() {
        assertThrows(ValidationException.class, () -> PageRequest.of(0, PageRequest.MAX_SIZE + 1));
    }
}
