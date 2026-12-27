package be.hepl.axal.books.service;

import be.hepl.axal.books.entity.Author;
import be.hepl.axal.books.repository.AuthorRepository;

import java.util.List;

public class AuthorService {
    private final AuthorRepository repository;

    public AuthorService(AuthorRepository repository) {
        this.repository = repository;
    }

    public List<Author> findAll() {
        return repository.findAll();
    }
}
