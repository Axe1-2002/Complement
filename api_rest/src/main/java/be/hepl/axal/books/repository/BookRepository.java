package be.hepl.axal.books.repository;

import java.util.List;
import java.util.Optional;

import be.hepl.axal.books.dto.BookSearchCriteria;
import be.hepl.axal.books.entity.Book;


public interface BookRepository {
    List<Book> findAll(BookSearchCriteria criteria);

    Optional<Book> findById(int id);
}
