package be.hepl.axal.books.repository;

import java.util.Optional;

import be.hepl.axal.books.entity.Client;

public interface ClientRepository {
    Client create(Client client);

    Optional<Client> findById(int id);
}
