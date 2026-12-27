package be.hepl.axal.books.dto;

import java.math.BigDecimal;

public class BookSearchCriteria {
    private String title;
    private Integer authorId;
    private Integer subjectId;
    private BigDecimal maxPrice;

    // Constructors

    public BookSearchCriteria() {
    }

    public BookSearchCriteria(String title, Integer authorId, Integer subjectId, BigDecimal maxPrice) {
        this.title = title;
        this.authorId = authorId;
        this.subjectId = subjectId;
        this.maxPrice = maxPrice;
    }

    // Getters

    public String getTitle() {
        return title;
    }

    public Integer getAuthorId() {
        return authorId;
    }

    public Integer getSubjectId() {
        return subjectId;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    // Setters

    public void setTitle(String title) {
        this.title = title;
    }

    public void setAuthorId(Integer authorId) {
        this.authorId = authorId;
    }

    public void setSubjectId(Integer subjectId) {
        this.subjectId = subjectId;
    }

    public void setMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }
}
