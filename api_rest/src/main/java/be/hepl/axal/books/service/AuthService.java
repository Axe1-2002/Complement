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
    private final MailSender mailer;

    public AuthService(ClientRepository clients, TokenManager tokens, MailSender mailer) {
        this.clients = clients;
        this.tokens = tokens;
        this.mailer = mailer;
    }

    private String validateName(String name) {
        if (name == null || name.isBlank() || name.strip().length() > 100) {
            throw new BadRequestException("Nom et prénom obligatoires (100 caractères maximum chacun)");
        }
        return name.strip();
    }

    private String validateEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new BadRequestException("Adresse e-mail obligatoire");
        }
        String trimmed = email.strip();
        if (trimmed.length() > 255) {
            throw new BadRequestException("Adresse e-mail trop longue (255 caractères maximum)");
        }
        int at = trimmed.indexOf('@');
        if (at <= 0 || trimmed.indexOf('.', at) < 0) {
            throw new BadRequestException("Adresse e-mail invalide");
        }
        return trimmed;
    }

    public Client register(RegisterRequest request) {
        String lastName = validateName(request.getLastName());
        String firstName = validateName(request.getFirstName());
        String email = validateEmail(request.getEmail());
        Client client = clients.create(new Client(null, lastName, firstName, email));
        // Best-effort : géré dans MailSender, ne fait jamais échouer l'inscription.
        mailer.sendWelcomeEmail(client);
        return client;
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
