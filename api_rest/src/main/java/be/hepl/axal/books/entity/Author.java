package be.hepl.axal.books.entity;

import java.time.LocalDate;

public class Author {
    private Integer id;
    private String lastName;
    private String firstName;
    private LocalDate birthDate;

    // Constructors

    public Author() {

    }

    public Author(Integer id, String lastName, String firstName, LocalDate birthDate) {
        this.id = id;
        this.lastName = lastName;
        this.firstName = firstName;
        this.birthDate = birthDate;
    }

    // Getters

    public Integer getId() {
        return id;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    // Setters

    public void setId(Integer id) {
        this.id = id;
    }

    public void setLastName(String lastName){
        this.lastName = lastName;
    }

    public void setFirstName(String firstName){
        this.firstName = firstName;
    }

    public void setBirthDate(LocalDate birthDate){
        this.birthDate = birthDate;
    }
}
