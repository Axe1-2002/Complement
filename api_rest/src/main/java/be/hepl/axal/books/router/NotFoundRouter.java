package be.hepl.axal.books.router;

import be.hepl.axal.books.exception.NotFoundException;
import com.sun.net.httpserver.HttpExchange;

public class NotFoundRouter extends ApiRouter {
    @Override
    protected void route(HttpExchange exchange, String method, String path) {
        throw new NotFoundException("Route inconnue");
    }
}
