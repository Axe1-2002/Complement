package com.hepl.axal.client.achat.securise;

import com.hepl.axal.protocol.bspp.BSPP;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.Map;

final class CartPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Id", "Titre", "Quantité", "Prix unitaire", "Total"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable cart = new JTable(model);
    private final Map<Integer, CartLine> lines = new LinkedHashMap<>();
    private final JButton removeButton = new JButton("Retirer du panier");
    private final JButton cancelButton = new JButton("Annuler le panier");
    private final JButton payButton = new JButton("Payer");

    CartPanel() {
        super(new BorderLayout(5, 5));
        setBorder(BorderFactory.createTitledBorder("Panier"));
        add(new JScrollPane(cart), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(removeButton);
        actions.add(cancelButton);
        actions.add(payButton);
        add(actions, BorderLayout.SOUTH);
        cart.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    }

    boolean isEmpty() {
        return lines.isEmpty();
    }

    void add(BSPP.Book book, int quantity) {
        CartLine line = lines.get(book.id);
        if (line == null) lines.put(book.id, new CartLine(book, quantity));
        else line.quantity += quantity;
        refresh();
    }

    int selectedBookId() {
        int row = cart.getSelectedRow();
        return row < 0 ? -1 : ((Number) model.getValueAt(cart.convertRowIndexToModel(row), 0)).intValue();
    }

    int selectedQuantity() {
        int bookId = selectedBookId();
        CartLine line = lines.get(bookId);
        if (line == null) return 0;
        String value = JOptionPane.showInputDialog(this, "Quantité à retirer :",
                Math.min(1, line.quantity));
        if (value == null) return 0;
        try {
            int amount = Integer.parseInt(value.trim());
            if (amount > 0 && amount <= line.quantity) return amount;
        } catch (NumberFormatException ignored) {
            // Report invalid input below.
        }
        JOptionPane.showMessageDialog(this,
                "La quantité doit être positive et ne pas dépasser le panier.",
                "Panier", JOptionPane.ERROR_MESSAGE);
        return 0;
    }

    void remove(int bookId, int quantity) {
        CartLine line = lines.get(bookId);
        if (line == null || quantity <= 0 || quantity > line.quantity) {
            throw new IllegalArgumentException("La quantité à retirer est invalide.");
        }
        line.quantity -= quantity;
        if (line.quantity == 0) lines.remove(bookId);
        refresh();
    }

    void clear() {
        lines.clear();
        refresh();
    }

    void setConnected(boolean connected) {
        removeButton.setEnabled(connected);
        cancelButton.setEnabled(connected);
        payButton.setEnabled(connected);
    }

    void setBusy(boolean busy) {
        if (busy) {
            removeButton.setEnabled(false);
            cancelButton.setEnabled(false);
            payButton.setEnabled(false);
        }
    }

    void onRemove(Runnable action) {
        removeButton.addActionListener(event -> action.run());
    }

    void onCancel(Runnable action) {
        cancelButton.addActionListener(event -> action.run());
    }

    void onPay(Runnable action) {
        payButton.addActionListener(event -> action.run());
    }

    private void refresh() {
        model.setRowCount(0);
        for (CartLine line : lines.values()) {
            model.addRow(new Object[]{line.book.id, line.book.title, line.quantity,
                    String.format(java.util.Locale.US, "%.2f", line.book.price),
                    String.format(java.util.Locale.US, "%.2f",
                            line.book.price * line.quantity)});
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
}
