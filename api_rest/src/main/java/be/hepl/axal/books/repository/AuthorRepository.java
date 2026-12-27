package be.hepl.axal.books.repository;

import java.util.List;

import be.hepl.axal.books.entity.Author;

public interface AuthorRepository {
    List<Author> findAll();
}
