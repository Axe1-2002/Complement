package com.hepl.axal.client.encodage;

import com.hepl.axal.protocol.obep.OBEP;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.List;

public final class ClientEncodage extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final String DEFAULT_HOST = "alpha.azernet.xyz";
    private static final int DEFAULT_PORT = 5000;
    private static final int NETWORK_TIMEOUT_MS = 10000;
    private final String host;
    private final int port;
    private transient Socket socket;
    private transient BufferedInputStream input;
    private transient BufferedOutputStream output;

    private final JTextField titleField = new JTextField();
    private final JTextField isbnField = new JTextField();
    private final JComboBox<OBEP.Author> authors = new JComboBox<>();
    private final JComboBox<OBEP.Subject> subjects = new JComboBox<>();
    private final JSpinner pages = new JSpinner(new SpinnerNumberModel(0, 0, 2000, 10));
    private final JSpinner year = new JSpinner(new SpinnerNumberModel(1900, 1900, 2100, 1));
    private final JSpinner price = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 999.99, 0.5));
    private final JSpinner stock = new JSpinner(new SpinnerNumberModel(0, 0, 1000, 1));
    private final DefaultTableModel booksModel = new DefaultTableModel(
            new Object[]{"Id", "Titre", "Auteur", "Sujet", "ISBN", "Pages", "Année", "Prix", "Stock"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable books = new JTable(booksModel);
    private final JButton addAuthorButton = new JButton("Ajouter");
    private final JButton addSubjectButton = new JButton("Ajouter");
    private final JButton addBookButton = new JButton("Ajouter nouveau livre");
    private final JButton clearButton = new JButton("Vider les champs");
    private final JMenuItem loginItem = new JMenuItem("Login");
    private final JMenuItem logoutItem = new JMenuItem("Logout");

    public ClientEncodage(String host, int port) {
        super("Application Encodage");
        this.host = host;
        this.port = port;
        buildUi();
        setLoggedOutState();
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1068, 326);
        setLocationRelativeTo(null);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(4, 10, 0, 7));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(2, 0, 2, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 0;

        addField(form, c, 0, 0, "Titre :", titleField, 4);
        addField(form, c, 0, 1, "ISBN :", isbnField, 3);
        addField(form, c, 0, 2, "Pages :", pages, 1);
        addField(form, c, 2, 2, "Année du publication :", year, 1);
        addField(form, c, 0, 3, "Prix :", price, 1);
        addField(form, c, 2, 3, "Stock :", stock, 1);

        addField(form, c, 5, 0, "Auteur :", authors, 2);
        c.gridx = 8;
        c.gridy = 0;
        c.gridwidth = 1;
        c.weightx = 0;
        form.add(addAuthorButton, c);
        addField(form, c, 5, 1, "Sujet :", subjects, 2);
        c.gridx = 8;
        c.gridy = 1;
        form.add(addSubjectButton, c);

        c.gridx = 4;
        c.gridy = 1;
        c.gridwidth = 1;
        c.gridheight = 2;
        c.weightx = 0;
        form.add(clearButton, c);
        c.gridheight = 1;
        c.gridx = 5;
        c.gridy = 2;
        c.gridwidth = 4;
        c.weightx = 1;
        form.add(addBookButton, c);

        addAuthorButton.setBackground(new Color(173, 216, 230));
        addSubjectButton.setBackground(new Color(173, 216, 230));
        clearButton.setBackground(new Color(255, 165, 0));
        addBookButton.setBackground(new Color(144, 238, 144));
        addBookButton.setFont(addBookButton.getFont().deriveFont(16f));

        JPanel center = new JPanel(new BorderLayout());
        JPanel content = new JPanel(new BorderLayout());
        content.add(form, BorderLayout.NORTH);
        JLabel caption = new JLabel("Liste des livres encodés lors de cette session :");
        caption.setFont(caption.getFont().deriveFont(Font.BOLD, 14f));
        caption.setForeground(new Color(32, 73, 135));
        caption.setBorder(BorderFactory.createEmptyBorder(12, 10, 2, 0));
        books.setRowHeight(20);
        books.getColumnModel().getColumn(0).setPreferredWidth(35);
        books.getColumnModel().getColumn(1).setPreferredWidth(250);
        JPanel bookList = new JPanel(new BorderLayout());
        bookList.add(caption, BorderLayout.NORTH);
        bookList.add(new JScrollPane(books), BorderLayout.CENTER);
        content.add(bookList, BorderLayout.CENTER);
        center.add(content, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JMenu session = new JMenu("Session");
        JMenuItem quitItem = new JMenuItem("Quitter");
        session.add(loginItem);
        session.add(logoutItem);
        session.addSeparator();
        session.add(quitItem);
        JMenuBar menuBar = new JMenuBar();
        menuBar.add(session);
        setJMenuBar(menuBar);

        loginItem.addActionListener(e -> login());
        logoutItem.addActionListener(e -> logout());
        quitItem.addActionListener(e -> dispose());
        addAuthorButton.addActionListener(e -> addAuthor());
        addSubjectButton.addActionListener(e -> addSubject());
        addBookButton.addActionListener(e -> addBook());
        clearButton.addActionListener(e -> clearFields());
    }

    private void addField(JPanel panel, GridBagConstraints c, int x, int y,
                          String label, java.awt.Component component, int width) {
        c.gridx = x;
        c.gridy = y;
        c.gridwidth = 1;
        c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = x + 1;
        c.gridwidth = width;
        c.weightx = 1;
        panel.add(component, c);
        c.gridwidth = 1;
    }

    private void setLoggedOutState() {
        clearButton.setEnabled(false);
        addBookButton.setEnabled(false);
        addAuthorButton.setEnabled(false);
        addSubjectButton.setEnabled(false);
        loginItem.setEnabled(true);
        logoutItem.setEnabled(false);
        booksModel.setRowCount(0);
        clearFields();
        authors.setModel(new DefaultComboBoxModel<OBEP.Author>());
        subjects.setModel(new DefaultComboBoxModel<OBEP.Subject>());
    }

    private void setLoggedInState() {
        clearButton.setEnabled(true);
        addBookButton.setEnabled(true);
        addAuthorButton.setEnabled(true);
        addSubjectButton.setEnabled(true);
        loginItem.setEnabled(false);
        logoutItem.setEnabled(true);
    }

    private void login() {
        JPanel panel = new JPanel(new GridLayout(2, 2, 5, 5));
        JTextField user = new JTextField();
        JPasswordField password = new JPasswordField();
        panel.add(new JLabel("Login :"));
        panel.add(user);
        panel.add(new JLabel("Password :"));
        panel.add(password);
        int choice = JOptionPane.showConfirmDialog(this, panel, "Entrée en session",
                JOptionPane.OK_CANCEL_OPTION);
        if (choice != JOptionPane.OK_OPTION || user.getText().isEmpty()
                || password.getPassword().length == 0) {
            return;
        }
        try {
            openConnection();
            List<String> response = exchange(OBEP.buildLogin(user.getText(),
                    new String(password.getPassword())));
            requireOk(response, "LOGIN");
            loadAuthors();
            loadSubjects();
            setLoggedInState();
        } catch (IOException | OBEP.ProtocolException ex) {
            closeConnection();
            setLoggedOutState();
            showError("Entrée en session", ex.getMessage());
        }
    }

    private void logout() {
        try {
            if (socket != null) {
                requireOk(exchange(OBEP.buildLogout()), "LOGOUT");
            }
        } catch (IOException | OBEP.ProtocolException ex) {
            showError("Fermeture de session", ex.getMessage());
        } finally {
            closeConnection();
            setLoggedOutState();
        }
    }

    private void addAuthor() {
        String lastName = inputText("Nouvel auteur", "Nom ?");
        if (lastName == null) return;
        String firstName = inputText("Nouvel auteur", "Prénom ?");
        if (firstName == null) return;
        String birthDate = inputText("Nouvel auteur", "Date de naissance (yyyy-mm-dd) ?");
        if (birthDate == null) return;
        try {
            List<String> response = exchange(OBEP.buildAddAuthor(lastName, firstName, birthDate));
            int id = OBEP.responseId("ADD_AUTHOR", response);
            loadAuthors();
            showMessage("Ajout d'auteur", "Auteur ajouté (id " + id + ").");
        } catch (IOException | OBEP.ProtocolException ex) {
            showError("Ajout d'auteur", ex.getMessage());
        }
    }

    private void addSubject() {
        String name = inputText("Nouveau sujet", "Nom ?");
        if (name == null) return;
        try {
            List<String> response = exchange(OBEP.buildAddSubject(name));
            int id = OBEP.responseId("ADD_SUBJECT", response);
            loadSubjects();
            showMessage("Ajout de sujet", "Sujet ajouté (id " + id + ").");
        } catch (IOException | OBEP.ProtocolException ex) {
            showError("Ajout de sujet", ex.getMessage());
        }
    }

    private void addBook() {
        OBEP.Author author = (OBEP.Author) authors.getSelectedItem();
        OBEP.Subject subject = (OBEP.Subject) subjects.getSelectedItem();
        if (author == null || subject == null) {
            showError("Ajout de livre", "Sélectionnez un auteur et un sujet.");
            return;
        }
        String title = titleField.getText();
        String isbn = isbnField.getText();
        try {
            pages.commitEdit();
            year.commitEdit();
            price.commitEdit();
            stock.commitEdit();
        } catch (ParseException ex) {
            showError("Ajout de livre", "Les valeurs numériques saisies sont invalides.");
            return;
        }
        int pageCount = ((Number) pages.getValue()).intValue();
        int publishYear = ((Number) year.getValue()).intValue();
        double bookPrice = ((Number) price.getValue()).doubleValue();
        int stockQuantity = ((Number) stock.getValue()).intValue();
        if (title.isEmpty() || isbn.isEmpty() || pageCount <= 0) {
            showError("Ajout de livre", "Le titre, l'ISBN et le nombre de pages sont obligatoires.");
            return;
        }
        try {
            List<String> response = exchange(OBEP.buildAddBook(author.id, subject.id, title, isbn,
                    pageCount, stockQuantity, bookPrice, publishYear));
            int id = OBEP.responseId("ADD_BOOK", response);
            booksModel.addRow(new Object[]{id, title, author.toString(), subject.toString(), isbn,
                    pageCount, publishYear, String.format(java.util.Locale.US, "%.2f", bookPrice),
                    stockQuantity});
            showMessage("Ajout de livre", "Livre ajouté.");
        } catch (IOException | OBEP.ProtocolException ex) {
            showError("Ajout de livre", ex.getMessage());
        }
    }

    private void loadAuthors() throws IOException, OBEP.ProtocolException {
        List<String> response = exchange(OBEP.buildGetAuthors());
        DefaultComboBoxModel<OBEP.Author> model = new DefaultComboBoxModel<>();
        for (OBEP.Author author : OBEP.parseAuthors(response)) {
            model.addElement(author);
        }
        authors.setModel(model);
    }

    private void loadSubjects() throws IOException, OBEP.ProtocolException {
        List<String> response = exchange(OBEP.buildGetSubjects());
        DefaultComboBoxModel<OBEP.Subject> model = new DefaultComboBoxModel<>();
        for (OBEP.Subject subject : OBEP.parseSubjects(response)) {
            model.addElement(subject);
        }
        subjects.setModel(model);
    }

    private void openConnection() throws IOException {
        closeConnection();
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), NETWORK_TIMEOUT_MS);
        socket.setSoTimeout(NETWORK_TIMEOUT_MS);
        input = new BufferedInputStream(socket.getInputStream());
        output = new BufferedOutputStream(socket.getOutputStream());
    }

    private List<String> exchange(String request) throws IOException, OBEP.ProtocolException {
        if (socket == null || output == null) throw new IOException("Aucune connexion au serveur.");
        byte[] data = request.getBytes(StandardCharsets.UTF_8);
        if (data.length == 0 || data.length > OBEP.MAX_MESSAGE) {
            throw new OBEP.ProtocolException("Requête trop longue.");
        }
        try {
            output.write((Integer.toString(data.length) + "\n").getBytes(StandardCharsets.US_ASCII));
            output.write(data);
            output.flush();
            int length = readLengthHeader();
            if (length < 1 || length > OBEP.MAX_MESSAGE) {
                throw new OBEP.ProtocolException("Réponse du serveur invalide.");
            }
            byte[] response = readFully(length);
            return OBEP.decode(new String(response, StandardCharsets.UTF_8));
        } catch (IOException | OBEP.ProtocolException ex) {

            closeConnection();
            setLoggedOutState();
            throw ex;
        }
    }

    private int readLengthHeader() throws IOException, OBEP.ProtocolException {
        StringBuilder header = new StringBuilder();
        int value;
        while ((value = input.read()) != '\n') {
            if (value < 0) throw new EOFException("Connexion fermée par le serveur.");
            if (header.length() >= Integer.toString(OBEP.MAX_MESSAGE).length()) {
                throw new OBEP.ProtocolException("En-tête de longueur invalide.");
            }
            if (value < '0' || value > '9') {
                throw new OBEP.ProtocolException("En-tête de longueur invalide.");
            }
            header.append((char) value);
        }
        if (header.length() == 0) throw new OBEP.ProtocolException("En-tête de longueur invalide.");
        try {
            return Integer.parseInt(header.toString());
        } catch (NumberFormatException ex) {
            throw new OBEP.ProtocolException("En-tête de longueur invalide.");
        }
    }

    private byte[] readFully(int length) throws IOException {
        byte[] data = new byte[length];
        int offset = 0;
        while (offset < length) {
            int read = input.read(data, offset, length - offset);
            if (read < 0) throw new EOFException("Connexion fermée par le serveur.");
            offset += read;
        }
        return data;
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

    @Override
    public void dispose() {
        closeConnection();
        super.dispose();
    }

    private void clearFields() {
        titleField.setText("");
        isbnField.setText("");
        pages.setValue(0);
        price.setValue(0.0);
        year.setValue(1900);
        stock.setValue(0);
    }

    private String inputText(String title, String question) {
        return JOptionPane.showInputDialog(this, question, title, JOptionPane.QUESTION_MESSAGE);
    }

    private void showMessage(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private static void requireOk(List<String> response, String command)
            throws OBEP.ProtocolException {
        if (OBEP.responseStatus(command, response) != 1) {
            throw new OBEP.ProtocolException(response.size() > 2
                    ? response.get(2) : "Réponse du serveur invalide.");
        }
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
        SwingUtilities.invokeLater(() -> new ClientEncodage(host, serverPort).setVisible(true));
    }
}
