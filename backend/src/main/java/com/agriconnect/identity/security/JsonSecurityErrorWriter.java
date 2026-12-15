package com.agriconnect.identity.security;

import com.agriconnect.shared.web.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** Writes 401/403 responses in the standard ApiError shape so the website can show a clear message. */
@Component
public class JsonSecurityErrorWriter {

    private final ObjectMapper objectMapper;

    public JsonSecurityErrorWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    AuthenticationEntryPoint unauthorized() {
        return (request, response, ex) -> write(response, ApiError.of(401, "SESSION_INVALID",
                "Your session is invalid or has expired. Please log in again."));
    }

    AccessDeniedHandler forbidden() {
        return (request, response, ex) -> write(response, ApiError.of(403, "FORBIDDEN",
                "You do not have permission for this action."));
    }

    private void write(HttpServletResponse response, ApiError error) throws IOException {
        response.setStatus(error.status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), error);
    }
}
