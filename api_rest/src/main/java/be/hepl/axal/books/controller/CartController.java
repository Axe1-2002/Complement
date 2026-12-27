package be.hepl.axal.books.controller;

import be.hepl.axal.books.dto.AddCartItemRequest;
import be.hepl.axal.books.dto.UpdateCartItemRequest;
import be.hepl.axal.books.service.CartService;
import be.hepl.axal.books.util.HttpUtils;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

public class CartController {
    private final CartService service;

    public CartController(CartService service) {
        this.service = service;
    }

    public void getCart(HttpExchange exchange, int clientId) throws IOException {
        HttpUtils.sendJson(exchange, 200, service.getCart(clientId));
    }

    public void addItem(HttpExchange exchange, int clientId) throws IOException {
        AddCartItemRequest request = HttpUtils.readJson(exchange, AddCartItemRequest.class);
        service.addItem(clientId, request);
        HttpUtils.sendNoContent(exchange);
    }

    public void updateItem(HttpExchange exchange, int clientId, int bookId) throws IOException {
        UpdateCartItemRequest request = HttpUtils.readJson(exchange, UpdateCartItemRequest.class);
        service.updateItem(clientId, bookId, request);
        HttpUtils.sendNoContent(exchange);
    }

    public void removeItem(HttpExchange exchange, int clientId, int bookId) throws IOException {
        service.removeItem(clientId, bookId);
        HttpUtils.sendNoContent(exchange);
    }

    public void clear(HttpExchange exchange, int clientId) throws IOException {
        service.clear(clientId);
        HttpUtils.sendNoContent(exchange);
    }

    public void purchase(HttpExchange exchange, int clientId) throws IOException {
        service.purchase(clientId);
        HttpUtils.sendNoContent(exchange);
    }
}
