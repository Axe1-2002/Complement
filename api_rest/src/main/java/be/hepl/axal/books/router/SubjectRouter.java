package be.hepl.axal.books.router;

import be.hepl.axal.books.controller.SubjectController;
import be.hepl.axal.books.exception.NotFoundException;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

public class SubjectRouter extends ApiRouter {
    private final SubjectController controller;

    public SubjectRouter(SubjectController controller) {
        this.controller = controller;
    }

    @Override
    protected void route(HttpExchange exchange, String method, String path) throws IOException {
        if (!path.equals("/api/subjects")) {
            throw new NotFoundException("Route inconnue");
        }
        if (!method.equals("GET")) {
            methodNotAllowed(exchange, "GET");
        }
        controller.getAll(exchange);
    }
}
