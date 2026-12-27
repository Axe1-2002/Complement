package com.hepl.axal.model.entity;

import java.time.LocalDate;


public final class Author implements Entity {
    public final int id;
    public final String lastName;
    public final String firstName;
    public final LocalDate birthDate;

    public Author(int id, String lastName, String firstName, LocalDate birthDate) {
        this.id = id;
        this.lastName = lastName;
        this.firstName = firstName;
        this.birthDate = birthDate;
    }

    public Author(int id, String lastName, String firstName) {
        this(id, lastName, firstName, null);
    }

    public Author(String lastName, String firstName, LocalDate birthDate) {
        this(0, lastName, firstName, birthDate);
    }


    public Author(String lastName, String firstName) {
        this(0, lastName, firstName);
    }

    @Override
    public int getId() {
        return id;
    }
}
