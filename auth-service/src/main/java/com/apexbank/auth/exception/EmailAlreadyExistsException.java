package com.apexbank.auth.exception;

public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException(String email) {
        super("Account already exists for email: " + email);
    }
}
