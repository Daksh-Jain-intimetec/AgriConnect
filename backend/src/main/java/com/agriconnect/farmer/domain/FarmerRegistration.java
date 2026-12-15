package com.agriconnect.farmer.domain;

import com.agriconnect.identity.domain.PasswordPolicy;
import com.agriconnect.shared.domain.Validator;

/** What a farmer submits on the public registration form. */
public record FarmerRegistration(String fullName, String mobile, String email, String village, String district,
                                 String state, String password) {

    static final int NAME_MAX = 120;
    static final int PLACE_MAX = 80;

    public void validate() {
        Validator validator = new Validator()
                .required("fullName", fullName, "Full name")
                .maxLength("fullName", fullName, NAME_MAX, "Full name")
                .required("mobile", mobile, "Mobile number").mobile("mobile", mobile)
                .required("email", email, "Email").email("email", email)
                .required("district", district, "District")
                .maxLength("district", district, PLACE_MAX, "District")
                .maxLength("village", village, NAME_MAX, "Village")
                .maxLength("state", state, PLACE_MAX, "State");
        PasswordPolicy.apply(validator, "password", password);
        validator.throwIfInvalid();
    }
}
