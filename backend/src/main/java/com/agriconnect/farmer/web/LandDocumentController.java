package com.agriconnect.farmer.web;

import com.agriconnect.farmer.application.LandRecordService;
import com.agriconnect.identity.security.CurrentUserProvider;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Serves a land document to its owner or an admin, always as a download so the browser never runs it. */
@RestController
public class LandDocumentController {

    private final LandRecordService lands;
    private final CurrentUserProvider currentUser;

    public LandDocumentController(LandRecordService lands, CurrentUserProvider currentUser) {
        this.lands = lands;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/land-records/{landRecordId}/documents/{documentId}")
    public ResponseEntity<byte[]> download(@PathVariable long landRecordId, @PathVariable long documentId) {
        var file = lands.open(currentUser.current(), landRecordId, documentId);
        String name = file.document().originalName();
        ContentDisposition disposition = name.chars().allMatch(c -> c >= 0x20 && c < 0x7F)
                ? ContentDisposition.attachment().filename(name).build()
                : ContentDisposition.attachment().filename(name, java.nio.charset.StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.document().contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(file.content());
    }
}
