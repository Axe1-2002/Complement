package be.hepl.axal.books.router;

import be.hepl.axal.books.controller.AuthController;
import be.hepl.axal.books.exception.NotFoundException;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

public class AuthRouter extends ApiRouter {
    private final AuthController controller;

    public AuthRouter(AuthController controller) {
        this.controller = controller;
    }

    @Override
    protected void route(HttpExchange exchange, String method, String path) throws IOException {
        if (!path.equals("/api/auth/register") && !path.equals("/api/auth/login")
                && !path.equals("/api/auth/logout")) {
            throw new NotFoundException("Route inconnue");
        }
        if (!method.equals("POST")) {
            methodNotAllowed(exchange, "POST");
        }
        if (path.equals("/api/auth/register")) {
            controller.register(exchange);
        } else if (path.equals("/api/auth/login")) {
            controller.login(exchange);
        } else {
            controller.logout(exchange);
        }
    }
}
