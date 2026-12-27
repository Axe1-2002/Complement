package com.hepl.axal.model.viewmodel;


public final class AuthorSearchVM {
    public final Integer id;
    public final String lastName;
    public final String firstName;


    public AuthorSearchVM() {
        this(null, null, null);
    }


    public AuthorSearchVM(Integer id, String lastName, String firstName) {
        this.id = id;
        this.lastName = lastName;
        this.firstName = firstName;
    }
}
