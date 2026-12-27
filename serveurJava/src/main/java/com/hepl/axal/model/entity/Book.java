package com.hepl.axal.model.entity;

import java.math.BigDecimal;


public final class Book implements Entity {
    public final int id, authorId, subjectId, pageCount, stockQuantity, publishYear;
    public final String title, isbn, authorLastName, authorFirstName, subjectName;
    public final BigDecimal price;

    @Override
    public int getId() { return id; }

    public Book(int id, int authorId, int subjectId, String title, String isbn,
                int pageCount, int stockQuantity, BigDecimal price, int publishYear,
                String authorLastName, String authorFirstName, String subjectName) {
        this.id = id;
        this.authorId = authorId;
        this.subjectId = subjectId;
        this.title = title;
        this.isbn = isbn;
        this.pageCount = pageCount;
        this.stockQuantity = stockQuantity;
        this.price = price;
        this.publishYear = publishYear;
        this.authorLastName = authorLastName;
        this.authorFirstName = authorFirstName;
        this.subjectName = subjectName;
    }
}
