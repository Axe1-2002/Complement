package com.hepl.axal.model.entity;


public final class Client implements Entity {
    public final int id;
    public final String lastName, firstName;

    public Client(int id, String lastName, String firstName) {
        this.id = id;
        this.lastName = lastName;
        this.firstName = firstName;
    }

    @Override
    public int getId() { return id; }
}
