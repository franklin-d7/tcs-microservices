package com.tcs.bank.customer.domain.security;

import com.tcs.bank.customer.domain.exception.InvalidCustomerPasswordException;

import java.nio.charset.StandardCharsets;

public final class BCryptPasswordPolicy {

    public static final int MINIMUM_UTF8_BYTES = 8;
    public static final int MAXIMUM_UTF8_BYTES = 72;

    private BCryptPasswordPolicy() {
    }

    public static void validate(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new InvalidCustomerPasswordException();
        }

        int utf8Length = rawPassword.getBytes(StandardCharsets.UTF_8).length;
        if (utf8Length < MINIMUM_UTF8_BYTES || utf8Length > MAXIMUM_UTF8_BYTES) {
            throw new InvalidCustomerPasswordException();
        }
    }
}
