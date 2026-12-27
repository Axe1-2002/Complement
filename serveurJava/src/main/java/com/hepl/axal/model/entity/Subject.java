package com.hepl.axal.model.entity;


public final class Subject implements Entity {
    public final int id;
    public final String name;

    public Subject(int id, String name) {
        this.id = id;
        this.name = name;
    }


    public Subject(String name) {
        this(0, name);
    }

    @Override
    public int getId() {
        return id;
    }
}
