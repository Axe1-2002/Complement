package com.hepl.axal.model.viewmodel;


public final class SubjectSearchVM {
    public final Integer id;
    public final String name;


    public SubjectSearchVM() {
        this(null, null);
    }


    public SubjectSearchVM(Integer id, String name) {
        this.id = id;
        this.name = name;
    }
}
