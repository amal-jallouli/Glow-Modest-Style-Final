package com.glowmodest.profile;

public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException(String email) {
        super("A profile already exists with email: " + email);
    }
}
