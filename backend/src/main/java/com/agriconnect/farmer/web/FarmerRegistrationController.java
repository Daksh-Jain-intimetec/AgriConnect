package com.agriconnect.farmer.web;

import com.agriconnect.farmer.application.FarmerRegistrationService;
import com.agriconnect.farmer.domain.FarmerRegistration;
import com.agriconnect.farmer.web.FarmerDtos.RegisterRequest;
import com.agriconnect.farmer.web.FarmerDtos.RegisteredResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FarmerRegistrationController {

    private final FarmerRegistrationService registration;

    public FarmerRegistrationController(FarmerRegistrationService registration) {
        this.registration = registration;
    }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisteredResponse register(@RequestBody RegisterRequest request) {
        var result = registration.register(new FarmerRegistration(request.fullName(), request.mobile(),
                request.email(), request.location(), request.password()));
        return new RegisteredResponse(result.user().id(), result.profile().farmerCode(),
                "Registration successful. Verify your mobile number to start booking.");
    }
}
