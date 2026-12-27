package be.hepl.axal.books.service;

import be.hepl.axal.books.auth.TokenManager;
import be.hepl.axal.books.dto.LoginRequest;
import be.hepl.axal.books.dto.RegisterRequest;
import be.hepl.axal.books.entity.Client;
import be.hepl.axal.books.exception.BadRequestException;
import be.hepl.axal.books.exception.UnauthorizedException;
import be.hepl.axal.books.repository.ClientRepository;

public class AuthService {
    private final ClientRepository clients;
    private final TokenManager tokens;

    public AuthService(ClientRepository clients, TokenManager tokens) {
        this.clients = clients;
        this.tokens = tokens;
    }

    private String validateName(String name) {
        if (name == null || name.isBlank() || name.strip().length() > 100) {
            throw new BadRequestException("Nom et prénom obligatoires (100 caractères maximum chacun)");
        }
        return name.strip();
    }

    public Client register(RegisterRequest request) {
        String lastName = validateName(request.getLastName());
        String firstName = validateName(request.getFirstName());
        return clients.create(new Client(null, lastName, firstName));
    }

    public String login(LoginRequest request) {
        String lastName = validateName(request.getLastName());
        String firstName = validateName(request.getFirstName());
        if (request.getClientId() == null || request.getClientId() <= 0) {
            throw new BadRequestException("Numéro de client invalide");
        }

        Client client = clients.findById(request.getClientId()).orElse(null);
        if (client == null || !lastName.equals(client.getLastName()) || !firstName.equals(client.getFirstName())) {
            throw new UnauthorizedException("Identifiants incorrects");
        }
        return tokens.createToken(client.getId());
    }

    public int requireClientId(String token) {
        Integer clientId = tokens.getUserId(token);
        if (clientId == null) {
            throw new UnauthorizedException("Token invalide");
        }
        return clientId;
    }

    public void logout(String token) {
        if (!tokens.removeToken(token)) {
            throw new UnauthorizedException("Token invalide");
        }
    }
}
