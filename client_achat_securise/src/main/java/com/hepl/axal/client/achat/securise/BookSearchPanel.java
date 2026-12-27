package com.hepl.axal.client.achat.securise;

import com.hepl.axal.protocol.bspp.BSPP;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

final class BookSearchPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JTextField title = new JTextField(12);
    private final JTextField author = new JTextField(12);
    private final JTextField subject = new JTextField(12);
    private final JCheckBox priceFilter = new JCheckBox("Prix maximum :");
    private final JSpinner maximumPrice =
            new JSpinner(new SpinnerNumberModel(0.0, 0.0, 99999.0, 1.0));
    private final JButton searchButton = new JButton("Rechercher");
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
    private final JButton addButton = new JButton("Ajouter au panier");
    private final DefaultTableModel booksModel = new DefaultTableModel(
            new Object[]{"Id", "Titre", "Auteur", "Sujet", "ISBN", "Prix", "Stock"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable books = new JTable(booksModel);
    private final List<BSPP.Book> displayedBooks = new ArrayList<>();

    BookSearchPanel() {
        super(new BorderLayout(5, 5));
        setBorder(BorderFactory.createTitledBorder("Recherche de livres"));
        JPanel criteria = new JPanel(new FlowLayout(FlowLayout.LEFT));
        criteria.add(new JLabel("Titre :"));
        criteria.add(title);
        criteria.add(new JLabel("Auteur :"));
        criteria.add(author);
        criteria.add(new JLabel("Sujet :"));
        criteria.add(subject);
        criteria.add(priceFilter);
        criteria.add(maximumPrice);
        criteria.add(searchButton);
        add(criteria, BorderLayout.NORTH);
        add(new JScrollPane(books), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(new JLabel("Quantité :"));
        actions.add(quantity);
        actions.add(addButton);
        add(actions, BorderLayout.SOUTH);

        books.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        maximumPrice.setEnabled(false);
        priceFilter.addActionListener(event ->
                maximumPrice.setEnabled(priceFilter.isSelected() && searchButton.isEnabled()));
    }

    BSPP.BookCriteria criteria() throws ParseException {
        Double price = null;
        if (priceFilter.isSelected()) {
            maximumPrice.commitEdit();
            price = ((Number) maximumPrice.getValue()).doubleValue();
            if (!Double.isFinite(price) || price < 0) {
                throw new ParseException("Prix maximum invalide.", 0);
            }
        }
        return new BSPP.BookCriteria(title.getText().trim(), author.getText().trim(),
                subject.getText().trim(), price);
    }

    int requestedQuantity() throws ParseException {
        quantity.commitEdit();
        int requested = ((Number) quantity.getValue()).intValue();
        if (requested <= 0) throw new ParseException("Quantité invalide.", 0);
        return requested;
    }

    BSPP.Book selectedBook() {
        int row = books.getSelectedRow();
        return row < 0 ? null : displayedBooks.get(books.convertRowIndexToModel(row));
    }

    void showBooks(List<BSPP.Book> result) {
        booksModel.setRowCount(0);
        displayedBooks.clear();
        displayedBooks.addAll(result);
        for (BSPP.Book book : result) {
            booksModel.addRow(new Object[]{book.id, book.title, book.author, book.subject,
                    book.isbn, String.format(java.util.Locale.US, "%.2f", book.price),
                    book.stockQuantity});
        }
    }

    void clear() {
        showBooks(List.of());
    }

    void setConnected(boolean connected) {
        searchButton.setEnabled(connected);
        addButton.setEnabled(connected);
        priceFilter.setEnabled(connected);
        maximumPrice.setEnabled(connected && priceFilter.isSelected());
        title.setEnabled(connected);
        author.setEnabled(connected);
        subject.setEnabled(connected);
        quantity.setEnabled(connected);
    }

    void setBusy(boolean busy) {
        if (busy) {
            searchButton.setEnabled(false);
            addButton.setEnabled(false);
            title.setEnabled(false);
            author.setEnabled(false);
            subject.setEnabled(false);
            priceFilter.setEnabled(false);
            maximumPrice.setEnabled(false);
            quantity.setEnabled(false);
        }
    }

    void onSearch(Runnable action) {
        searchButton.addActionListener(event -> action.run());
    }

    void onAdd(Runnable action) {
        addButton.addActionListener(event -> action.run());
    }
}
