package be.hepl.axal.books.service;

import be.hepl.axal.books.entity.Subject;
import be.hepl.axal.books.repository.SubjectRepository;

import java.util.List;

public class SubjectService {
    private final SubjectRepository repository;

    public SubjectService(SubjectRepository repository) {
        this.repository = repository;
    }

    public List<Subject> findAll() {
        return repository.findAll();
    }
}
