package com.agriconnect.farmer.domain;

/** A file as received from the browser, before its type has been checked. */
public record Upload(String originalName, byte[] content) {
}
