package com.tcs.bank.customer.domain.model;

import com.tcs.bank.customer.domain.exception.InvalidCustomerDataException;

import java.util.UUID;

public abstract class Person {

    private final UUID id;
    private String name;
    private Gender gender;
    private int age;
    private String identification;
    private String address;
    private String phone;

    protected Person(
            UUID id,
            String name,
            Gender gender,
            int age,
            String identification,
            String address,
            String phone
    ) {
        this.id = requireId("id", id);
        replacePersonalData(name, gender, age, identification, address, phone);
    }

    public final UUID id() {
        return id;
    }

    public final String name() {
        return name;
    }

    public final Gender gender() {
        return gender;
    }

    public final int age() {
        return age;
    }

    public final String identification() {
        return identification;
    }

    public final String address() {
        return address;
    }

    public final String phone() {
        return phone;
    }

    protected final void replacePersonalData(
            String name,
            Gender gender,
            int age,
            String identification,
            String address,
            String phone
    ) {
        this.name = requireText("name", name, 120);
        this.gender = requireGender(gender);
        this.age = requireAge(age);
        this.identification = requireText("identification", identification, 64);
        this.address = requireText("address", address, 255);
        this.phone = requireText("phone", phone, 40);
    }

    protected static UUID requireId(String field, UUID value) {
        if (value == null) {
            throw new InvalidCustomerDataException("%s is required.".formatted(field));
        }
        return value;
    }

    protected static String requireText(String field, String value, int maximumLength) {
        if (value == null || value.isBlank()) {
            throw new InvalidCustomerDataException("%s is required.".formatted(field));
        }

        var normalized = value.trim();
        if (normalized.length() > maximumLength) {
            throw new InvalidCustomerDataException("%s must not exceed %d characters.".formatted(field, maximumLength));
        }
        return normalized;
    }

    private static Gender requireGender(Gender value) {
        if (value == null) {
            throw new InvalidCustomerDataException("gender is required.");
        }
        return value;
    }

    private static int requireAge(int value) {
        if (value < 0 || value > 150) {
            throw new InvalidCustomerDataException("age must be between 0 and 150.");
        }
        return value;
    }
}
