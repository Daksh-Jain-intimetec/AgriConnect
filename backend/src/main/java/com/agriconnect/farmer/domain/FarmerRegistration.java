package com.agriconnect.farmer.domain;

import com.agriconnect.identity.domain.PasswordPolicy;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.shared.domain.Validator;

/** What a farmer submits on the public registration form. The place is checked against the picklists separately. */
public record FarmerRegistration(String fullName, String mobile, String email, LocationSelection location,
                                 String password) {

    static final int NAME_MAX = 120;

    public void validate() {
        Validator validator = new Validator()
                .required("fullName", fullName, "Full name")
                .maxLength("fullName", fullName, NAME_MAX, "Full name")
                .required("mobile", mobile, "Mobile number").mobile("mobile", mobile)
                .required("email", email, "Email").email("email", email);
        PasswordPolicy.apply(validator, "password", password);
        validator.throwIfInvalid();
    }
}
