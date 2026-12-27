package be.hepl.axal.books.router;

import be.hepl.axal.books.controller.AuthController;
import be.hepl.axal.books.controller.CartController;
import be.hepl.axal.books.exception.NotFoundException;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

public class CartRouter extends ApiRouter {
    private final CartController cart;
    private final AuthController auth;

    public CartRouter(CartController cart, AuthController auth) {
        this.cart = cart;
        this.auth = auth;
    }

    @Override
    protected void route(HttpExchange exchange, String method, String path) throws IOException {
        if (path.equals("/api/cart")) {
            if (method.equals("GET")) {
                cart.getCart(exchange, auth.requireAuthentication(exchange));
            } else if (method.equals("DELETE")) {
                cart.clear(exchange, auth.requireAuthentication(exchange));
            } else {
                methodNotAllowed(exchange, "GET, DELETE");
            }
        } else if (path.equals("/api/cart/items") || path.equals("/api/cart/purchase")) {
            if (!method.equals("POST")) {
                methodNotAllowed(exchange, "POST");
            }
            int clientId = auth.requireAuthentication(exchange);
            if (path.equals("/api/cart/items")) {
                cart.addItem(exchange, clientId);
            } else {
                cart.purchase(exchange, clientId);
            }
        } else if (path.startsWith("/api/cart/items/")) {
            int bookId = readId(path, "/api/cart/items/");
            if (method.equals("PUT")) {
                cart.updateItem(exchange, auth.requireAuthentication(exchange), bookId);
            } else if (method.equals("DELETE")) {
                cart.removeItem(exchange, auth.requireAuthentication(exchange), bookId);
            } else {
                methodNotAllowed(exchange, "PUT, DELETE");
            }
        } else {
            throw new NotFoundException("Route inconnue");
        }
    }
}
