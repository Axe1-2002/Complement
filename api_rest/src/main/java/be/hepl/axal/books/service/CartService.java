package be.hepl.axal.books.service;

import be.hepl.axal.books.dto.AddCartItemRequest;
import be.hepl.axal.books.dto.UpdateCartItemRequest;
import be.hepl.axal.books.dto.CartResponse;
import be.hepl.axal.books.dto.CartItemResponse;
import be.hepl.axal.books.entity.Book;
import be.hepl.axal.books.entity.Caddy;
import be.hepl.axal.books.entity.CaddyItem;
import be.hepl.axal.books.entity.Client;
import be.hepl.axal.books.exception.BadRequestException;
import be.hepl.axal.books.exception.ConflictException;
import be.hepl.axal.books.exception.NotFoundException;
import be.hepl.axal.books.repository.CartRepository;
import be.hepl.axal.books.repository.ClientRepository;

import java.math.BigDecimal;

public class CartService {
    private final CartRepository carts;
    private final ClientRepository clients;
    private final MailSender mailer;

    public CartService(CartRepository carts, ClientRepository clients, MailSender mailer) {
        this.carts = carts;
        this.clients = clients;
        this.mailer = mailer;
    }

    public CartResponse getCart(int clientId) {
        CartResponse response = new CartResponse();
        Caddy cart = carts.findByClientId(clientId).orElse(null);
        if (cart == null) {
            return response;
        }
        response.setId(cart.getId());
        BigDecimal total = BigDecimal.ZERO;
        for (CaddyItem item : cart.getItems()) {
            Book book = item.getBook();
            BigDecimal subtotal = book.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            response.getItems().add(new CartItemResponse(book.getId(), book.getTitle(),
                    book.getPrice(), item.getQuantity(), subtotal));
            total = total.add(subtotal);
        }
        response.setAmount(total);
        return response;
    }

    private int validateQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new BadRequestException("Quantité entière strictement positive requise");
        }
        return quantity;
    }

    private void checkResult(CartRepository.ItemResult result) {
        switch (result) {
            case SUCCESS -> { }
            case ITEM_NOT_FOUND -> throw new NotFoundException("Article absent du panier");
            case BOOK_NOT_FOUND -> throw new NotFoundException("Livre introuvable");
            case INSUFFICIENT_STOCK -> throw new ConflictException("Stock insuffisant");
            case INVALID_QUANTITY -> throw new BadRequestException("Quantité invalide ou trop grande");
        }
    }

    public void addItem(int clientId, AddCartItemRequest request) {
        if (request.getBookId() == null || request.getBookId() <= 0) {
            throw new BadRequestException("Identifiant de livre invalide");
        }
        checkResult(carts.addItem(clientId, request.getBookId(), validateQuantity(request.getQuantity())));
    }

    public void updateItem(int clientId, int bookId, UpdateCartItemRequest request) {
        checkResult(carts.updateItem(clientId, bookId, validateQuantity(request.getQuantity())));
    }

    public void removeItem(int clientId, int bookId) {
        checkResult(carts.removeItem(clientId, bookId));
    }

    public void clear(int clientId) {
        carts.clear(clientId);
    }

    public void purchase(int clientId) {
        // Capture le panier avant paiement pour construire le ticket de caisse.
        Caddy cart = carts.findByClientId(clientId).orElse(null);
        if (!carts.purchase(clientId)) {
            throw new ConflictException("Panier vide ou déjà payé");
        }
        if (cart != null) {
            Client client = clients.findById(clientId).orElse(null);
            if (client != null) {
                // Best-effort : géré dans MailSender, ne fait jamais échouer l'achat.
                mailer.sendReceiptEmail(client, cart);
            }
        }
    }
}
