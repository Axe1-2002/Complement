package be.hepl.axal.books.router;

import be.hepl.axal.books.exception.ApiException;
import be.hepl.axal.books.exception.BadRequestException;
import be.hepl.axal.books.exception.NotFoundException;
import be.hepl.axal.books.util.HttpUtils;
import be.hepl.axal.books.util.Trace;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;

public abstract class ApiRouter implements HttpHandler {
    @Override
    public final void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        Trace.log("HTTP", method + " " + path);
        try {
            if ("OPTIONS".equals(method)) {
                HttpUtils.sendOptions(exchange);
                return;
            }
            route(exchange, method, path);
        } catch (ApiException e) {
            if (e.getStatusCode() == 401) {
                exchange.getResponseHeaders().set("WWW-Authenticate", "Bearer");
            }
            HttpUtils.sendError(exchange, e.getStatusCode(), e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            HttpUtils.sendError(exchange, 500, "Erreur interne du serveur");
        } finally {
            exchange.close();
        }
    }

    protected abstract void route(HttpExchange exchange, String method, String path) throws IOException;

    protected void methodNotAllowed(HttpExchange exchange, String allowed) {
        exchange.getResponseHeaders().set("Allow", allowed + ", OPTIONS");
        throw new ApiException(405, "Méthode non autorisée");
    }

    protected int readId(String path, String prefix) {
        String value = path.substring(prefix.length());
        if (value.isEmpty() || value.contains("/")) {
            throw new NotFoundException("Route inconnue");
        }
        try {
            int id = Integer.parseInt(value);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException e) {
            throw new BadRequestException("Identifiant invalide");
        }
        throw new BadRequestException("Identifiant strictement positif requis");
    }
}
