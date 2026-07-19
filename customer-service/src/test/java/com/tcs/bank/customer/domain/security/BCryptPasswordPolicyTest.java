package com.tcs.bank.customer.domain.security;

import com.tcs.bank.customer.domain.exception.InvalidCustomerPasswordException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BCryptPasswordPolicyTest {

    @Test
    void acceptsAsciiPasswordsAtTheUtf8ByteBoundaries() {
        assertThatCode(() -> BCryptPasswordPolicy.validate("a".repeat(8))).doesNotThrowAnyException();
        assertThatCode(() -> BCryptPasswordPolicy.validate("a".repeat(72))).doesNotThrowAnyException();
    }

    @Test
    void rejectsAsciiPasswordsOutsideTheUtf8ByteBoundaries() {
        assertThatThrownBy(() -> BCryptPasswordPolicy.validate("a".repeat(7)))
                .isInstanceOf(InvalidCustomerPasswordException.class);
        assertThatThrownBy(() -> BCryptPasswordPolicy.validate("a".repeat(73)))
                .isInstanceOf(InvalidCustomerPasswordException.class);
    }

    @Test
    void acceptsUnicodePasswordsAtTheUtf8ByteBoundaries() {
        assertThatCode(() -> BCryptPasswordPolicy.validate("😀".repeat(2))).doesNotThrowAnyException();
        assertThatCode(() -> BCryptPasswordPolicy.validate("é".repeat(36))).doesNotThrowAnyException();
    }

    @Test
    void rejectsUnicodePasswordsOutsideTheUtf8ByteBoundaries() {
        assertThatThrownBy(() -> BCryptPasswordPolicy.validate("😀"))
                .isInstanceOf(InvalidCustomerPasswordException.class);
        assertThatThrownBy(() -> BCryptPasswordPolicy.validate("é".repeat(37)))
                .isInstanceOf(InvalidCustomerPasswordException.class);
    }
}
