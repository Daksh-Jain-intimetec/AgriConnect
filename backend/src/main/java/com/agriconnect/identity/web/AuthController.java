package com.agriconnect.identity.web;

import com.agriconnect.identity.application.AuthenticationService;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.identity.web.IdentityDtos.LoginRequest;
import com.agriconnect.identity.web.IdentityDtos.LoginResponse;
import com.agriconnect.identity.web.IdentityDtos.UserSummary;
import com.agriconnect.shared.domain.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationService authentication;
    private final CurrentUserProvider currentUser;
    private final UserRepository users;

    public AuthController(AuthenticationService authentication, CurrentUserProvider currentUser, UserRepository users) {
        this.authentication = authentication;
        this.currentUser = currentUser;
        this.users = users;
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        var result = authentication.login(request.login(), request.password());
        return new LoginResponse(result.token().value(), result.token().expiresAt(), UserSummary.from(result.user()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout() {
        authentication.logout(currentUser.current().userId());
    }

    @GetMapping("/me")
    public UserSummary me() {
        long userId = currentUser.current().userId();
        return users.findById(userId).map(UserSummary::from).orElseThrow(() -> new NotFoundException("User", userId));
    }
}
