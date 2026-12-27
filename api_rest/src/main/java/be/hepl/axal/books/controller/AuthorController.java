package be.hepl.axal.books.controller;

import be.hepl.axal.books.service.AuthorService;
import be.hepl.axal.books.util.HttpUtils;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

public class AuthorController {
    private final AuthorService service;

    public AuthorController(AuthorService service) {
        this.service = service;
    }

    public void getAll(HttpExchange exchange) throws IOException {
        HttpUtils.sendJson(exchange, 200, service.findAll());
    }
}
