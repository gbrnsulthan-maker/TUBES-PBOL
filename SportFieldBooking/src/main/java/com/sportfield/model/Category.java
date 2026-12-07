package com.sportfield.model;
public record Category(String name, boolean active) { @Override public String toString() { return name; } }
