package com.hepl.axal.protocol.bspp;

import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


public final class BSPP {
    private BSPP() {
    }

    public enum Command {
        CLIENT,
        SELECT_BOOK,
        ADD_CADDY_ITEM,
        DEL_CADDY_ITEM,
        CANCEL_CADDY,
        PAY_CADDY
    }


    public static Request client(String lastName, String firstName, String email, boolean newClient) {
        return new Request(Command.CLIENT, new ClientData(lastName, firstName, email, newClient));
    }


    public static Request selectBook(BookCriteria criteria) {
        return new Request(Command.SELECT_BOOK, Objects.requireNonNull(criteria, "criteria"));
    }


    public static Request addCaddyItem(int bookId, int quantity) {
        return new Request(Command.ADD_CADDY_ITEM, new CaddyItemData(bookId, quantity));
    }


    public static Request delCaddyItem(int bookId, int quantity) {
        return new Request(Command.DEL_CADDY_ITEM, new CaddyItemData(bookId, quantity));
    }


    public static Request cancelCaddy(int clientId) {
        return new Request(Command.CANCEL_CADDY, new ClientIdData(clientId));
    }


    public static Request payCaddy(int clientId) {
        return new Request(Command.PAY_CADDY, new ClientIdData(clientId));
    }


    public static Response clientResponse(int clientId) {
        return Response.success(Command.CLIENT, clientId);
    }


    public static Response booksResponse(Command command, List<Book> books) {
        if (command != Command.SELECT_BOOK) {
            throw new IllegalArgumentException("La commande doit être SELECT_BOOK.");
        }
        ArrayList<Book> bookCopy = new ArrayList<>(Objects.requireNonNull(books, "books"));
        return Response.success(command, bookCopy);
    }





    public static Response booleanResponse(Command command, boolean accepted, String error) {
        if (command == Command.CLIENT || command == Command.SELECT_BOOK) {
            throw new IllegalArgumentException("La commande ne peut pas avoir une réponse booléenne.");
        }
        return accepted ? Response.success(command, Boolean.TRUE)
                : Response.failure(command, error);
    }


    public static Response errorResponse(Command command, String error) {
        return Response.failure(command, error);
    }


    public static void write(ObjectOutputStream output, Request request) throws IOException {
        Objects.requireNonNull(output, "output").writeObject(Objects.requireNonNull(request, "request"));
        output.flush();
        output.reset();
    }


    public static void write(ObjectOutputStream output, Response response) throws IOException {
        Objects.requireNonNull(output, "output").writeObject(Objects.requireNonNull(response, "response"));
        output.flush();
        output.reset();
    }


    public static Request readRequest(ObjectInputStream input) throws IOException {
        Object value = readObject(input);
        if (!(value instanceof Request)) {
            throw new InvalidClassException("Objet BSPP invalide : requête attendue.");
        }
        return (Request) value;
    }


    public static Response readResponse(ObjectInputStream input) throws IOException {
        Object value = readObject(input);
        if (!(value instanceof Response)) {
            throw new InvalidClassException("Objet BSPP invalide : réponse attendue.");
        }
        return (Response) value;
    }

    private static Object readObject(ObjectInputStream input) throws IOException {
        try {
            return Objects.requireNonNull(input, "input").readObject();
        } catch (ClassNotFoundException ex) {
            throw new InvalidClassException("Classe BSPP inconnue : " + ex.getMessage());
        }
    }

    public static final class Request implements Serializable {
        private static final long serialVersionUID = 1L;

        public final Command command;

        public final Serializable data;

        private Request(Command command, Serializable data) {
            this.command = Objects.requireNonNull(command, "command");
            this.data = Objects.requireNonNull(data, "data");
        }
    }

    public static final class Response implements Serializable {
        private static final long serialVersionUID = 1L;

        public final Command command;

        public final boolean success;

        public final Serializable data;

        public final String error;

        private Response(Command command, boolean success, Serializable data, String error) {
            this.command = Objects.requireNonNull(command, "command");
            this.success = success;
            this.data = data;
            this.error = error;
            if (!success && (error == null || error.isEmpty())) {
                throw new IllegalArgumentException("Une erreur est requise pour une réponse négative.");
            }
        }

        private static Response success(Command command, Serializable data) {
            return new Response(command, true, data, null);
        }

        private static Response failure(Command command, String error) {
            return new Response(command, false, null,
                    error == null || error.isEmpty() ? "Opération refusée." : error);
        }
    }

    public static final class ClientData implements Serializable {
        private static final long serialVersionUID = 1L;

        public final String lastName;

        public final String firstName;

        public final String email;

        public final boolean newClient;

        private ClientData(String lastName, String firstName, String email, boolean newClient) {
            this.lastName = required(lastName, "lastName");
            this.firstName = required(firstName, "firstName");
            this.email = required(email, "email");
            this.newClient = newClient;
        }
    }

    public static final class ClientIdData implements Serializable {
        private static final long serialVersionUID = 1L;

        public final int clientId;

        private ClientIdData(int clientId) {
            this.clientId = positive(clientId, "clientId");
        }
    }

    public static final class CaddyItemData implements Serializable {
        private static final long serialVersionUID = 1L;

        public final int bookId;

        public final int quantity;

        private CaddyItemData(int bookId, int quantity) {
            this.bookId = positive(bookId, "bookId");
            this.quantity = positive(quantity, "quantity");
        }
    }

    public static final class BookCriteria implements Serializable {
        private static final long serialVersionUID = 1L;

        public final String title;

        public final String author;

        public final String subject;

        public final Double maximumPrice;

        public BookCriteria(String title, String author, String subject, Double maximumPrice) {
            this.title = optional(title);
            this.author = optional(author);
            this.subject = optional(subject);
            if (maximumPrice != null && maximumPrice < 0) {
                throw new IllegalArgumentException("maximumPrice doit être positif.");
            }
            this.maximumPrice = maximumPrice;
        }
    }

    public static final class Book implements Serializable {
        private static final long serialVersionUID = 1L;

        public final int id;

        public final String title;

        public final String author;

        public final String subject;

        public final String isbn;

        public final int pageCount;

        public final double price;

        public final int stockQuantity;

        public Book(int id, String title, String author, String subject, String isbn,
                    int pageCount, double price, int stockQuantity) {
            this.id = positive(id, "id");
            this.title = required(title, "title");
            this.author = required(author, "author");
            this.subject = required(subject, "subject");
            this.isbn = required(isbn, "isbn");
            this.pageCount = positive(pageCount, "pageCount");
            if (price < 0) throw new IllegalArgumentException("price doit être positif.");
            this.price = price;
            if (stockQuantity < 0) {
                throw new IllegalArgumentException("stockQuantity doit être positif ou nul.");
            }
            this.stockQuantity = stockQuantity;
        }
    }

    private static String required(String value, String name) {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException(name + " est obligatoire.");
        }
        return value;
    }

    private static String optional(String value) {
        return value == null ? "" : value;
    }

    private static int positive(int value, String name) {
        if (value <= 0) throw new IllegalArgumentException(name + " doit être positif.");
        return value;
    }
}
