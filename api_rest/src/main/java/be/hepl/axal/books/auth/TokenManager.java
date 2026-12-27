package be.hepl.axal.books.auth;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Gestion artisanale des tokens en memoire.
 * Un token est simplement associe a l'identifiant d'un utilisateur.
 */
public class TokenManager {
    private final Map<String, Integer> tokens = new HashMap<>();

    public synchronized String createToken(int userId) {
        String token = UUID.randomUUID().toString();
        tokens.put(token, userId);
        return token;
    }

    public synchronized Integer getUserId(String token) {
        return tokens.get(token);
    }

    public synchronized boolean removeToken(String token) {
        return tokens.remove(token) != null;
    }
}
