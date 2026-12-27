package be.hepl.axal.books.service;

import be.hepl.axal.books.dto.BookSearchCriteria;
import be.hepl.axal.books.entity.Book;
import be.hepl.axal.books.exception.BadRequestException;
import be.hepl.axal.books.exception.NotFoundException;
import be.hepl.axal.books.repository.BookRepository;

import java.util.List;

public class BookService {
    private final BookRepository books;

    public BookService(BookRepository books) {
        this.books = books;
    }

    public List<Book> search(BookSearchCriteria criteria) {
        if (criteria.getAuthorId() != null && criteria.getAuthorId() <= 0) {
            throw new BadRequestException("authorId doit être positif");
        }
        if (criteria.getSubjectId() != null && criteria.getSubjectId() <= 0) {
            throw new BadRequestException("subjectId doit être positif");
        }
        if (criteria.getMaxPrice() != null && criteria.getMaxPrice().signum() < 0) {
            throw new BadRequestException("Le prix maximum doit être positif ou nul");
        }
        return books.findAll(criteria);
    }

    public Book findById(int id) {
        Book book = books.findById(id).orElse(null);
        if (book == null) {
            throw new NotFoundException("Livre introuvable");
        }
        return book;
    }
}
