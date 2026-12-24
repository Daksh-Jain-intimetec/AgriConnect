package com.agriconnect.shared.domain;

/**
 * Hands out the next number of a named series (farmer codes, centre codes). Numbers are never reused, and two
 * parallel requests never get the same one.
 */
public interface CodeSequence {

    String FARMER = "FARMER";
    String CENTRE = "CENTRE";

    long next(String series);
}
