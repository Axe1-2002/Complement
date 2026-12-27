package be.hepl.axal.books.dto;

import java.math.BigDecimal;

public class CartItemResponse {
    private Integer bookId;
    private String title;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal subtotal;

    // Constructors

    public CartItemResponse() {
    }

    public CartItemResponse(Integer bookId, String title, BigDecimal price,
                            Integer quantity, BigDecimal subtotal) {
        this.bookId = bookId;
        this.title = title;
        this.price = price;
        this.quantity = quantity;
        this.subtotal = subtotal;
    }

    // Getters

    public Integer getBookId() {
        return bookId;
    }

    public String getTitle() {
        return title;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    // Setters

    public void setBookId(Integer bookId) {
        this.bookId = bookId;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }
}
