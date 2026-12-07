package com.sportfield.model;
public record User(String id, String name, String email, String phone, Role role, boolean active) {
 public enum Role { ADMIN, CUSTOMER }
 public User(String id, String name, String email, String phone, Role role) { this(id,name,email,phone,role,true); }
 public boolean isAdmin() { return role == Role.ADMIN; }
}
