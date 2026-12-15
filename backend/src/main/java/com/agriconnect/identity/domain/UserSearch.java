package com.agriconnect.identity.domain;

/** Optional filters for the admin user list; null means "any". */
public record UserSearch(String text, Role role, AccountStatus status) {
}
