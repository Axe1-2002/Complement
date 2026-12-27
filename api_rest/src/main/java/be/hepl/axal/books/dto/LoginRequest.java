package be.hepl.axal.books.dto;

public class LoginRequest {
    private String lastName;
    private String firstName;
    private Integer clientId;

    // Constructors

    public LoginRequest() {
    }

    public LoginRequest(String lastName, String firstName, Integer clientId) {
        this.lastName = lastName;
        this.firstName = firstName;
        this.clientId = clientId;
    }

    // Getters

    public String getLastName() {
        return lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public Integer getClientId() {
        return clientId;
    }

    // Setters

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public void setClientId(Integer clientId) {
        this.clientId = clientId;
    }
}
