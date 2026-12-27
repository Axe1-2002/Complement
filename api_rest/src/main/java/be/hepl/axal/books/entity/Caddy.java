package be.hepl.axal.books.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Caddy {
    private Integer id;
    private Client client;
    private LocalDateTime date;
    private BigDecimal amount;
    private boolean payed;
    private List<CaddyItem> items;

    // Constructors

    public Caddy() {
        this.amount = BigDecimal.ZERO;
        this.items = new ArrayList<>();
    }

    public Caddy(Integer id, Client client, LocalDateTime date, BigDecimal amount,
                 boolean payed, List<CaddyItem> items) {
        this.id = id;
        this.client = client;
        this.date = date;
        this.amount = amount;
        this.payed = payed;
        setItems(items);
    }

    // Getters

    public Integer getId() {
        return id;
    }

    public Client getClient() {
        return client;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public boolean isPayed() {
        return payed;
    }

    public List<CaddyItem> getItems() {
        return items;
    }

    // Setters

    public void setId(Integer id) {
        this.id = id;
    }

    public void setClient(Client client) {
        this.client = client;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public void setPayed(boolean payed) {
        this.payed = payed;
    }

    public void setItems(List<CaddyItem> items) {
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
    }
}
