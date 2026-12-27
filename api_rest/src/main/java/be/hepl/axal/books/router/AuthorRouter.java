package be.hepl.axal.books.router;

import be.hepl.axal.books.controller.AuthorController;
import be.hepl.axal.books.exception.NotFoundException;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

public class AuthorRouter extends ApiRouter {
    private final AuthorController controller;

    public AuthorRouter(AuthorController controller) {
        this.controller = controller;
    }

    @Override
    protected void route(HttpExchange exchange, String method, String path) throws IOException {
        if (!path.equals("/api/authors")) {
            throw new NotFoundException("Route inconnue");
        }
        if (!method.equals("GET")) {
            methodNotAllowed(exchange, "GET");
        }
        controller.getAll(exchange);
    }
}
