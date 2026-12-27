package be.hepl.axal.books.dto;

public class UpdateCartItemRequest {
    private Integer quantity;

    // Constructors

    public UpdateCartItemRequest() {
    }

    public UpdateCartItemRequest(Integer quantity) {
        this.quantity = quantity;
    }

    // Getters

    public Integer getQuantity() {
        return quantity;
    }

    // Setters

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
