package com.hepl.axal.client.achat;

import com.hepl.axal.protocol.bspp.BSPP;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ClientAchat extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String DEFAULT_HOST = "alpha.azernet.xyz";
    private static final int DEFAULT_PORT = 5001;
    private static final int NETWORK_TIMEOUT_MS = 10000;

    private final String host;
    private final int port;
    private transient Socket socket;
    private transient ObjectInputStream input;
    private transient ObjectOutputStream output;
    private int clientId = -1;
    private boolean busy;
    private boolean closeRequested;

    private final JTextField lastName = new JTextField();
    private final JTextField firstName = new JTextField();
    private final JTextField email = new JTextField();
    private final JCheckBox newClient = new JCheckBox("Nouveau client", true);
    private final JButton connectButton = new JButton("Valider le client");
    private final JButton disconnectButton = new JButton("Annuler la session");
    private final JLabel clientStatus = new JLabel("Aucun client sélectionné.");

    private final JTextField title = new JTextField();
    private final JTextField author = new JTextField();
    private final JTextField subject = new JTextField();
    private final JCheckBox priceFilter = new JCheckBox("Prix maximum :");
    private final JSpinner maximumPrice = new JSpinner(
            new SpinnerNumberModel(0.0, 0.0, 99999.0, 1.0));
    private final JButton searchButton = new JButton("Rechercher");
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
    private final JButton addButton = new JButton("Ajouter au panier");

    private final DefaultTableModel booksModel = readOnlyModel(
            "Id", "Titre", "Auteur", "Sujet", "ISBN", "Prix", "Stock");
    private final JTable books = new JTable(booksModel);
    private transient final List<BSPP.Book> displayedBooks = new ArrayList<>();
    private final DefaultTableModel cartModel = readOnlyModel(
            "Id", "Titre", "Quantité", "Prix unitaire", "Total");
    private final JTable cart = new JTable(cartModel);
    private transient final Map<Integer, CartLine> cartLines = new LinkedHashMap<>();
    private final JButton removeButton = new JButton("Retirer du panier");
    private final JButton cancelButton = new JButton("Annuler le panier et la session");
    private final JButton payButton = new JButton("Payer");
    private final JLabel status = new JLabel("Déconnecté.");

    public ClientAchat(String host, int port) {
        super("Client Achat");
        this.host = host;
        this.port = port;
        buildUi();
        setSessionState(false);
    }

    private static DefaultTableModel readOnlyModel(Object... columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                closeRequested = true;
                closeWindow();
            }
        });

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        root.add(buildClientPanel(), BorderLayout.NORTH);
        root.add(buildShoppingPanel(), BorderLayout.CENTER);
        root.add(status, BorderLayout.SOUTH);
        setContentPane(root);

        connectButton.addActionListener(event -> connectClient());
        disconnectButton.addActionListener(event -> cancelSession());
        searchButton.addActionListener(event -> searchBooks());
        addButton.addActionListener(event -> addSelectedBook());
        removeButton.addActionListener(event -> removeSelectedItem());
        cancelButton.addActionListener(event -> cancelCart());
        payButton.addActionListener(event -> payCart());
        books.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cart.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    }

    private JPanel buildClientPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Client"));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(3, 5, 3, 5);
        constraints.fill = GridBagConstraints.HORIZONTAL;

        addField(panel, constraints, 0, "Nom :", lastName);
        addField(panel, constraints, 2, "Prénom :", firstName);
        constraints.gridx = 4;
        constraints.gridy = 0;
        panel.add(newClient, constraints);
        constraints.gridx = 5;
        panel.add(connectButton, constraints);
        constraints.gridx = 6;
        panel.add(disconnectButton, constraints);
        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.gridwidth = 1;
        constraints.weightx = 0;
        panel.add(new JLabel("Email :"), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1;
        panel.add(email, constraints);
        constraints.gridx = 0;
        constraints.gridy = 2;
        constraints.gridwidth = 7;
        panel.add(clientStatus, constraints);
        return panel;
    }

    private JPanel buildShoppingPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 8));
        panel.add(buildSearchPanel());
        panel.add(buildCartPanel());
        return panel;
    }

    private JPanel buildSearchPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Recherche de livres"));
        JPanel criteria = new JPanel(new FlowLayout(FlowLayout.LEFT));
        criteria.add(new JLabel("Titre :"));
        criteria.add(title);
        title.setColumns(12);
        criteria.add(new JLabel("Auteur :"));
        criteria.add(author);
        author.setColumns(12);
        criteria.add(new JLabel("Sujet :"));
        criteria.add(subject);
        subject.setColumns(12);
        criteria.add(priceFilter);
        criteria.add(maximumPrice);
        maximumPrice.setEnabled(false);
        priceFilter.addActionListener(event -> maximumPrice.setEnabled(priceFilter.isSelected()));
        criteria.add(searchButton);
        panel.add(criteria, BorderLayout.NORTH);
        panel.add(new JScrollPane(books), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(new JLabel("Quantité :"));
        actions.add(quantity);
        actions.add(addButton);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildCartPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Panier du client"));
        panel.add(new JScrollPane(cart), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(removeButton);
        actions.add(cancelButton);
        actions.add(payButton);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private void addField(JPanel panel, GridBagConstraints constraints, int x,
                          String label, JTextField field) {
        constraints.gridx = x;
        constraints.gridy = 0;
        constraints.gridwidth = 1;
        constraints.weightx = 0;
        panel.add(new JLabel(label), constraints);
        constraints.gridx = x + 1;
        constraints.weightx = 1;
        panel.add(field, constraints);
    }

    private void setSessionState(boolean connected) {
        lastName.setEnabled(!connected);
        firstName.setEnabled(!connected);
        email.setEnabled(!connected);
        newClient.setEnabled(!connected);
        connectButton.setEnabled(!connected);
        disconnectButton.setEnabled(connected);
        searchButton.setEnabled(connected);
        addButton.setEnabled(connected);
        removeButton.setEnabled(connected);
        cancelButton.setEnabled(connected);
        payButton.setEnabled(connected);
    }

    private void connectClient() {
        String customerLastName = lastName.getText().trim();
        String customerFirstName = firstName.getText().trim();
        String customerEmail = email.getText().trim();
        if (customerLastName.isEmpty() || customerFirstName.isEmpty()) {
            showError("Client", "Le nom et le prénom sont obligatoires.");
            return;
        }
        if (customerEmail.isEmpty() || !customerEmail.contains("@")) {
            showError("Client", "L'email est obligatoire et doit contenir '@'.");
            return;
        }

        boolean createClient = newClient.isSelected();
        runRequest("Connexion au serveur Achat...", () -> {
            openConnection();
            BSPP.Response response = exchange(BSPP.client(
                    customerLastName, customerFirstName, customerEmail, createClient));
            ensureAccepted(response, "Le serveur n'a pas identifié le client.");
            if (!(response.data instanceof Integer) || (Integer) response.data <= 0) {
                throw new IOException("Numéro de client invalide.");
            }
            return (Integer) response.data;
        }, id -> {
            clientId = id;
            clientStatus.setText("Client n°" + clientId + " : "
                    + customerFirstName + " " + customerLastName);
            setSessionState(true);
            status.setText("Client connecté.");
        });
    }

    private void searchBooks() {
        Double price = null;
        if (priceFilter.isSelected()) {
            try {
                maximumPrice.commitEdit();
                price = ((Number) maximumPrice.getValue()).doubleValue();
                if (!Double.isFinite(price) || price < 0) throw new java.text.ParseException("Prix", 0);
            } catch (java.text.ParseException ex) {
                showError("Recherche", "Encodez un prix maximum positif ou nul.");
                return;
            }
        }
        BSPP.BookCriteria criteria = new BSPP.BookCriteria(
                title.getText().trim(), author.getText().trim(), subject.getText().trim(), price);
        runRequest("Recherche en cours...", () -> {
            BSPP.Response response = exchange(BSPP.selectBook(criteria));
            ensureAccepted(response, "La recherche a échoué.");
            if (!(response.data instanceof List<?>)) {
                throw new IOException("Réponse de recherche invalide.");
            }
            return booksFromResponse(response.data);
        }, result -> {
            booksModel.setRowCount(0);
            displayedBooks.clear();
            displayedBooks.addAll(result);
            for (BSPP.Book book : result) {
                booksModel.addRow(new Object[]{book.id, book.title, book.author, book.subject,
                        book.isbn, formatPrice(book.price), book.stockQuantity});
            }
            status.setText(result.size() + " livre(s) trouvé(s).");
        });
    }

    private void addSelectedBook() {
        int row = books.getSelectedRow();
        if (row < 0) {
            showError("Panier", "Sélectionnez un livre.");
            return;
        }
        BSPP.Book selectedBook = displayedBooks.get(books.convertRowIndexToModel(row));
        int bookId = selectedBook.id;
        int amount;
        try {
            quantity.commitEdit();
            amount = ((Number) quantity.getValue()).intValue();
            if (amount <= 0) throw new java.text.ParseException("Quantité", 0);
        } catch (java.text.ParseException ex) {
            showError("Panier", "Encodez une quantité entière positive.");
            return;
        }
        runRequest("Ajout au panier...", () -> {
            BSPP.Response response = exchange(BSPP.addCaddyItem(bookId, amount));
            ensureAccepted(response, "Le livre ne peut pas être ajouté au panier.");
            return null;
        }, ignored -> {
            CartLine line = cartLines.get(bookId);
            if (line == null) {
                line = new CartLine(selectedBook, amount);
                cartLines.put(bookId, line);
            } else {
                line.quantity += amount;
            }
            refreshCart();
            status.setText("Article ajouté au panier.");
        });
    }

    private void removeSelectedItem() {
        int row = cart.getSelectedRow();
        if (row < 0) {
            showError("Panier", "Sélectionnez un article.");
            return;
        }
        int bookId = ((Number) cartModel.getValueAt(cart.convertRowIndexToModel(row), 0)).intValue();
        CartLine line = cartLines.get(bookId);
        int amount = askQuantity("Quantité à retirer", line.quantity);
        if (amount <= 0) return;
        runRequest("Modification du panier...", () -> {
            BSPP.Response response = exchange(BSPP.delCaddyItem(bookId, amount));
            ensureAccepted(response, "L'article ne peut pas être retiré du panier.");
            return null;
        }, ignored -> {
            line.quantity -= amount;
            if (line.quantity == 0) cartLines.remove(bookId);
            refreshCart();
            status.setText("Panier mis à jour.");
        });
    }

    private void cancelCart() {
        cancelSession();
    }

    private void payCart() {
        if (cartLines.isEmpty()) {
            showError("Paiement", "Le panier est vide.");
            return;
        }
        if (!confirm("Paiement", "Confirmer le paiement du panier ?")) return;
        runRequest("Paiement en cours...", () -> {
            BSPP.Response response = exchange(BSPP.payCaddy(clientId));
            ensureAccepted(response, "Le panier n'a pas pu être payé.");
            return null;
        }, ignored -> {
            resetSession();
            status.setText("Panier payé. Prêt pour un nouveau client.");
            if (!closeRequested) showMessage("Paiement", "Panier payé.");
        });
    }

    private void cancelSession() {
        if (clientId > 0 && !cartLines.isEmpty()
                && !confirm("Annuler", "Le panier sera annulé. Continuer ?")) return;
        if (clientId > 0) {
            runRequest("Fermeture de session...", () -> {
                BSPP.Response response = exchange(BSPP.cancelCaddy(clientId));
                ensureAccepted(response, "Le panier n'a pas pu être annulé.");
                return null;
            }, ignored -> resetSession());
        } else {
            resetSession();
        }
    }

    private void resetSession() {
        closeConnection();
        clientId = -1;
        cartLines.clear();
        booksModel.setRowCount(0);
        displayedBooks.clear();
        lastName.setText("");
        firstName.setText("");
        email.setText("");
        refreshCart();
        clientStatus.setText("Aucun client sélectionné.");
        setSessionState(false);
        status.setText("Déconnecté.");
    }

    private void openConnection() throws IOException {
        closeConnection();
        socket = new Socket();
        socket.connect(new java.net.InetSocketAddress(host, port), NETWORK_TIMEOUT_MS);
        socket.setSoTimeout(NETWORK_TIMEOUT_MS);
        output = new ObjectOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        output.flush();
        input = new ObjectInputStream(new BufferedInputStream(socket.getInputStream()));
    }

    private synchronized BSPP.Response exchange(BSPP.Request request) throws IOException {
        if (socket == null || input == null || output == null) {
            throw new IOException("Aucune connexion au serveur Achat.");
        }
        BSPP.write(output, request);
        BSPP.Response response = BSPP.readResponse(input);
        if (response.command != request.command) {
            throw new IOException("La réponse ne correspond pas à la commande envoyée.");
        }
        return response;
    }

    private void closeConnection() {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {

            }
        }
        socket = null;
        input = null;
        output = null;
    }

    private void closeWindow() {
        if (busy) {
            status.setText("Fermeture après la requête en cours...");
            return;
        }
        if (clientId > 0) {
            runRequest("Annulation avant fermeture...", () -> {
                ensureAccepted(exchange(BSPP.cancelCaddy(clientId)), "Annulation impossible.");
                return null;
            }, ignored -> resetSession());
        } else {
            closeConnection();
            dispose();
        }
    }

    private <T> void runRequest(String message, RequestTask<T> task,
                                RequestSuccess<T> success) {
        if (busy) return;
        setBusy(true);
        status.setText(message);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.run();
            }

            @Override
            protected void done() {
                try {
                    success.accept(get());
                } catch (Exception ex) {
                    Throwable cause = ex instanceof java.util.concurrent.ExecutionException
                            ? ex.getCause() : ex;

                    if (!(cause instanceof ServerRefusal) || clientId <= 0 || closeRequested) {
                        resetSession();
                    }
                    status.setText(cause instanceof ServerRefusal
                            ? "Opération refusée par le serveur." : "Erreur de communication.");
                    if (!closeRequested) showError("Achat", userMessage(ex));
                } finally {
                    setBusy(false);
                    if (closeRequested) closeWindow();
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        setSessionState(clientId > 0);
        if (busy) {
            lastName.setEnabled(false);
            firstName.setEnabled(false);
            email.setEnabled(false);
            newClient.setEnabled(false);
            connectButton.setEnabled(false);
            disconnectButton.setEnabled(false);
            searchButton.setEnabled(false);
            addButton.setEnabled(false);
            removeButton.setEnabled(false);
            cancelButton.setEnabled(false);
            payButton.setEnabled(false);
        }
    }

    private List<BSPP.Book> booksFromResponse(Object value) throws IOException {
        List<BSPP.Book> result = new ArrayList<>();
        for (Object item : (List<?>) value) {
            if (!(item instanceof BSPP.Book)) {
                throw new IOException("Réponse de livres invalide.");
            }
            result.add((BSPP.Book) item);
        }
        return result;
    }

    private void refreshCart() {
        cartModel.setRowCount(0);
        for (CartLine line : cartLines.values()) {
            cartModel.addRow(new Object[]{line.book.id, line.book.title, line.quantity,
                    formatPrice(line.book.price), formatPrice(line.book.price * line.quantity)});
        }
    }

    private int askQuantity(String title, int maximum) {
        Object value = JOptionPane.showInputDialog(this, "Quantité :", title,
                JOptionPane.QUESTION_MESSAGE, null, null, Math.min(1, maximum));
        if (value == null) return 0;
        try {
            int amount = Integer.parseInt(value.toString());
            return amount > 0 && amount <= maximum ? amount : 0;
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static String formatPrice(double price) {
        return String.format(java.util.Locale.US, "%.2f", price);
    }

    private static void ensureAccepted(BSPP.Response response, String fallback)
            throws IOException {
        if (!response.success || Boolean.FALSE.equals(response.data)) {
            throw serverError(response, fallback);
        }
    }

    private static ServerRefusal serverError(BSPP.Response response, String fallback) {
        return new ServerRefusal(response.error == null || response.error.isEmpty()
                ? fallback : response.error);
    }

    private static String userMessage(Exception exception) {
        Throwable cause = exception;
        while (cause.getCause() != null) cause = cause.getCause();
        if (cause instanceof SocketTimeoutException) return "Délai dépassé avec le serveur.";
        if (cause instanceof EOFException) return "Le serveur a fermé la connexion.";
        return cause.getMessage() == null ? "Erreur inconnue." : cause.getMessage();
    }

    private boolean confirm(String title, String message) {
        return JOptionPane.showConfirmDialog(this, message, title,
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    private void showMessage(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private static final class ServerRefusal extends IOException {
        private static final long serialVersionUID = 1L;

        private ServerRefusal(String message) {
            super(message);
        }
    }

    private static final class CartLine {
        private final BSPP.Book book;
        private int quantity;

        private CartLine(BSPP.Book book, int quantity) {
            this.book = book;
            this.quantity = quantity;
        }
    }

    @FunctionalInterface
    private interface RequestTask<T> {
        T run() throws Exception;
    }

    @FunctionalInterface
    private interface RequestSuccess<T> {
        void accept(T value);
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = DEFAULT_PORT;
        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
                if (port < 1 || port > 65535) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                System.err.println("Port invalide : " + args[1]);
                System.exit(1);
            }
        }
        final int serverPort = port;
        SwingUtilities.invokeLater(() ->
                new ClientAchat(host, serverPort).setVisible(true));
    }
}
