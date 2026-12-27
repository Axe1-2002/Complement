package be.hepl.axal.books.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class CartResponse {
    private Integer id;
    private BigDecimal amount = BigDecimal.ZERO;
    private List<CartItemResponse> items = new ArrayList<>();

    // Constructors

    public CartResponse() {
    }

    public CartResponse(Integer id, BigDecimal amount, List<CartItemResponse> items) {
        this.id = id;
        this.amount = amount;
        this.items = items;
    }

    // Getters

    public Integer getId() {
        return id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public List<CartItemResponse> getItems() {
        return items;
    }

    // Setters

    public void setId(Integer id) {
        this.id = id;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public void setItems(List<CartItemResponse> items) {
        this.items = items;
    }
}
