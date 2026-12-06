package com.sportfield.model;

public record User(String id, String name, String email, String phone, Role role) {
    public enum Role {
        ADMIN,
        CUSTOMER
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
