package be.hepl.axal.books.router;

import be.hepl.axal.books.controller.BookController;
import be.hepl.axal.books.exception.NotFoundException;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

public class BookRouter extends ApiRouter {
    private final BookController controller;

    public BookRouter(BookController controller) {
        this.controller = controller;
    }

    @Override
    protected void route(HttpExchange exchange, String method, String path) throws IOException {
        if (path.equals("/api/books")) {
            if (!method.equals("GET")) {
                methodNotAllowed(exchange, "GET");
            }
            controller.getAll(exchange);
        } else if (path.startsWith("/api/books/")) {
            int id = readId(path, "/api/books/");
            if (!method.equals("GET")) {
                methodNotAllowed(exchange, "GET");
            }
            controller.getById(exchange, id);
        } else {
            throw new NotFoundException("Route inconnue");
        }
    }
}
