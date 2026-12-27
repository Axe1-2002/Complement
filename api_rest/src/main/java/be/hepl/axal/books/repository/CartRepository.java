package be.hepl.axal.books.repository;

import java.util.Optional;

import be.hepl.axal.books.entity.Caddy;

public interface CartRepository {
    enum ItemResult {
        SUCCESS, ITEM_NOT_FOUND, BOOK_NOT_FOUND, INSUFFICIENT_STOCK, INVALID_QUANTITY
    }

    Optional<Caddy> findByClientId(int clientId);

    ItemResult addItem(int clientId, int bookId, int quantity);

    ItemResult updateItem(int clientId, int bookId, int quantity);

    ItemResult removeItem(int clientId, int bookId);

    void clear(int clientId);

    boolean purchase(int clientId);
}
