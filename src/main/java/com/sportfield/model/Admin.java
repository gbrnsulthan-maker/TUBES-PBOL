package com.sportfield.model;

public class Admin extends User {
    public Admin() {
    }

    public Admin(long id, String name, String email, String phone, boolean active) {
        super(id, name, email, phone, active);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }
}
