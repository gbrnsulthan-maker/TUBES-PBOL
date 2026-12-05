package com.sportfield.model;

public class Customer extends User {
    public Customer() {
    }

    public Customer(long id, String name, String email, String phone, boolean active) {
        super(id, name, email, phone, active);
    }

    @Override
    public String getRole() {
        return "CUSTOMER";
    }
}
