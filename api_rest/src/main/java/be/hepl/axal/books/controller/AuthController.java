package be.hepl.axal.books.controller;

import be.hepl.axal.books.dto.LoginRequest;
import be.hepl.axal.books.dto.RegisterRequest;
import be.hepl.axal.books.entity.Client;
import be.hepl.axal.books.service.AuthService;
import be.hepl.axal.books.util.HttpUtils;
import be.hepl.axal.books.util.Trace;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public void register(HttpExchange exchange) throws IOException {
        RegisterRequest request = HttpUtils.readJson(exchange, RegisterRequest.class);
        Trace.log("CONTROLLER", "AuthController.register() : JSON -> RegisterRequest -> appel du Service");
        Client client = authService.register(request);
        HttpUtils.sendJson(exchange, 201, Map.of("clientId", client.getId()));
    }

    public void login(HttpExchange exchange) throws IOException {
        LoginRequest request = HttpUtils.readJson(exchange, LoginRequest.class);
        Trace.log("CONTROLLER", "AuthController.login() : JSON -> LoginRequest -> appel du Service");
        String token = authService.login(request);
        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        HttpUtils.sendJson(exchange, 200, response);
    }

    /**
     * Verifie qu'une requete contient un token Bearer valide
     * et retourne l'identifiant de l'utilisateur authentifie.
     */
    public int requireAuthentication(HttpExchange exchange) {
        String token = HttpUtils.readBearerToken(exchange);
        return authService.requireClientId(token);
    }

    public void logout(HttpExchange exchange) throws IOException {
        String token = HttpUtils.readBearerToken(exchange);
        Trace.log("CONTROLLER", "AuthController.logout() -> appel du Service");
        authService.logout(token);
        HttpUtils.sendNoContent(exchange);
    }
}
