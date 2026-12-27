package be.hepl.axal.books.entity;

public class CaddyItem {
    private Integer id;
    private Book book;
    private int quantity;

    // Constructors

    public CaddyItem() {
    }

    public CaddyItem(Integer id, Book book, int quantity) {
        this.id = id;
        this.book = book;
        this.quantity = quantity;
    }

    // Getters

    public Integer getId() {
        return id;
    }

    public Book getBook() {
        return book;
    }

    public int getQuantity() {
        return quantity;
    }

    // Setters

    public void setId(Integer id) {
        this.id = id;
    }

    public void setBook(Book book) {
        this.book = book;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
