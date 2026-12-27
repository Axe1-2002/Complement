package be.hepl.axal.books.entity;

public class Subject {
    private Integer id;
    private String name;

    // Constructors

    public Subject() {

    }

    public Subject(Integer id, String name) {
        this.id = id;
        this.name = name;
    }

    // Getters

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    // Setters

    public void setId(Integer id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }
}
