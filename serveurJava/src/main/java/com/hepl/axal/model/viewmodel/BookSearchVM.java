package com.hepl.axal.model.viewmodel;

import java.math.BigDecimal;


public final class BookSearchVM {
    public final Integer id;
    public final String title, authorLastName, authorFirstName, subjectName;
    public final BigDecimal maximumPrice;
    public final String authorText;

    public BookSearchVM(Integer id, String title, String authorLastName,
                        String authorFirstName, String subjectName, BigDecimal maximumPrice, String authorText) {
        this.authorText = authorText;
        this.id = id;
        this.title = title;
        this.authorLastName = authorLastName;
        this.authorFirstName = authorFirstName;
        this.subjectName = subjectName;
        this.maximumPrice = maximumPrice;
    }
}
