package com.hepl.axal.model.entity;


public final class CaddyItem implements Entity {
    public final int id, caddyId, bookId, quantity;

    public CaddyItem(int id, int caddyId, int bookId, int quantity) {
        this.id = id;
        this.caddyId = caddyId;
        this.bookId = bookId;
        this.quantity = quantity;
    }

    @Override
    public int getId() { return id; }
}
