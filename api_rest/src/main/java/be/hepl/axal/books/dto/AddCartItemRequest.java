package be.hepl.axal.books.dto;

public class AddCartItemRequest {
    private Integer bookId;
    private Integer quantity;

    // Constructors

    public AddCartItemRequest() {
    }

    public AddCartItemRequest(Integer bookId, Integer quantity) {
        this.bookId = bookId;
        this.quantity = quantity;
    }

    // Getters

    public Integer getBookId() {
        return bookId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    // Setters

    public void setBookId(Integer bookId) {
        this.bookId = bookId;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
