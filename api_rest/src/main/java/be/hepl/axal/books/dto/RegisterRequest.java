package be.hepl.axal.books.dto;

public class RegisterRequest {
    private String lastName;
    private String firstName;

    // Constructors

    public RegisterRequest() {
    }

    public RegisterRequest(String lastName, String firstName) {
        this.lastName = lastName;
        this.firstName = firstName;
    }

    // Getters

    public String getLastName() {
        return lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    // Setters

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }
}
