package be.hepl.axal.books.controller;

import be.hepl.axal.books.dto.BookSearchCriteria;
import be.hepl.axal.books.service.BookService;
import be.hepl.axal.books.util.HttpUtils;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.Map;

public class BookController {
    private final BookService service;

    public BookController(BookService service) {
        this.service = service;
    }

    public void getAll(HttpExchange exchange) throws IOException {
        Map<String, String> query = HttpUtils.parseQuery(exchange.getRequestURI().getRawQuery());
        BookSearchCriteria criteria = new BookSearchCriteria();
        criteria.setTitle(query.get("title"));
        criteria.setAuthorId(HttpUtils.parseOptionalInteger(query.get("authorId"), "authorId"));
        criteria.setSubjectId(HttpUtils.parseOptionalInteger(query.get("subjectId"), "subjectId"));
        criteria.setMaxPrice(HttpUtils.parseOptionalBigDecimal(query.get("maxPrice"), "maxPrice"));
        HttpUtils.sendJson(exchange, 200, service.search(criteria));
    }

    public void getById(HttpExchange exchange, int id) throws IOException {
        HttpUtils.sendJson(exchange, 200, service.findById(id));
    }
}
