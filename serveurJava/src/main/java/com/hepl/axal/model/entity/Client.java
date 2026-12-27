package com.hepl.axal.model.entity;


public final class Client implements Entity {
    public final int id;
    public final String lastName, firstName, email;

    public Client(int id, String lastName, String firstName, String email) {
        this.id = id;
        this.lastName = lastName;
        this.firstName = firstName;
        this.email = email;
    }

    @Override
    public int getId() { return id; }
}
