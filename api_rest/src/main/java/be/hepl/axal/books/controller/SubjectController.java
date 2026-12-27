package be.hepl.axal.books.controller;

import be.hepl.axal.books.service.SubjectService;
import be.hepl.axal.books.util.HttpUtils;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

public class SubjectController {
    private final SubjectService service;

    public SubjectController(SubjectService service) {
        this.service = service;
    }

    public void getAll(HttpExchange exchange) throws IOException {
        HttpUtils.sendJson(exchange, 200, service.findAll());
    }
}
