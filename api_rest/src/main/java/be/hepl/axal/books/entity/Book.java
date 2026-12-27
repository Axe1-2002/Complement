package be.hepl.axal.books.entity;

import java.math.BigDecimal;

public class Book {
    private Integer id;
    private Author author;
    private Subject subject;
    private String title;
    private String isbn;
    private int pageCount;
    private int stockQuantity;
    private BigDecimal price;
    private int publishYear;


    // Constructors

    public Book() {

    }

    public Book(Integer id, Author author, Subject subject, String title, String isbn, int pageCount, int stockQuantity, BigDecimal price, int publishYear) {
        this.id = id;
        this.author = author;
        this.subject = subject;
        this.title = title;
        this.isbn = isbn;
        this.pageCount = pageCount;
        this.stockQuantity = stockQuantity;
        this.price = price;
        this.publishYear = publishYear;
    }

    // Getters

    public Integer getId() {
        return id;
    }

    public Author getAuthor(){
        return author;
    }

    public Subject getSubject(){
        return subject;
    }

    public String getTitle(){
        return title;
    }

    public String getIsbn(){
        return isbn;
    }

    public int getPageCount() {
        return pageCount;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getPublishYear() {
        return publishYear;
    }

    // Setters

    public void setId(Integer id) {
        this.id = id;
    }

    public void setAuthor(Author author) {
        this.author = author;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public void setPageCount(int pageCount) {
        this.pageCount = pageCount;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public void setPublishYear(int publishYear) {
        this.publishYear = publishYear;
    }
}
