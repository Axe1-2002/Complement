package be.hepl.axal.books.repository;

import java.util.List;

import be.hepl.axal.books.entity.Subject;

public interface SubjectRepository {
    List<Subject> findAll();
}
