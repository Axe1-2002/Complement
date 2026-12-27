package com.hepl.axal.model.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;


public final class Caddy implements Entity {
    public final int id, clientId;
    public final LocalDateTime date;
    public final BigDecimal amount;
    public final boolean payed;

    public Caddy(int id, int clientId, LocalDateTime date, BigDecimal amount, boolean payed) {
        this.id = id;
        this.clientId = clientId;
        this.date = date;
        this.amount = amount;
        this.payed = payed;
    }

    @Override
    public int getId() { return id; }
}
