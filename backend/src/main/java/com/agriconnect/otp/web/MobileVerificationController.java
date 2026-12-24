package com.agriconnect.otp.web;

import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.otp.application.MobileVerificationService;
import com.agriconnect.otp.application.MobileVerificationService.Status;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/farmer/mobile-verification")
public class MobileVerificationController {

    private final MobileVerificationService service;
    private final CurrentUserProvider currentUser;

    public MobileVerificationController(MobileVerificationService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public Status status() {
        return service.status(currentUser.requireRole(Role.FARMER));
    }

    @PostMapping("/send")
    public Status send() {
        return service.send(currentUser.requireRole(Role.FARMER));
    }

    @PostMapping("/verify")
    public Status verify(@RequestBody CodeRequest request) {
        return service.verify(currentUser.requireRole(Role.FARMER), request == null ? null : request.code());
    }

    public record CodeRequest(String code) {
    }
}
