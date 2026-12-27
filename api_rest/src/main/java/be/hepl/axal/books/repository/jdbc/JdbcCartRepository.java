package be.hepl.axal.books.repository.jdbc;

import be.hepl.axal.books.config.Database;
import be.hepl.axal.books.entity.Caddy;
import be.hepl.axal.books.entity.CaddyItem;
import be.hepl.axal.books.entity.Client;
import be.hepl.axal.books.exception.ConflictException;
import be.hepl.axal.books.exception.NotFoundException;
import be.hepl.axal.books.repository.CartRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Optional;

public class JdbcCartRepository implements CartRepository {
    private final Database database;

    public JdbcCartRepository(Database database) {
        this.database = database;
    }

    @Override
    public Optional<Caddy> findByClientId(int clientId) {
        String sql = """
                SELECT c.id AS cart_id, c.date, c.amount, u.last_name AS client_last_name,
                       u.first_name AS client_first_name, u.email AS client_email,
                       i.id AS item_id, i.quantity, b.*
                FROM caddies c
                JOIN clients u ON u.id = c.client_id
                LEFT JOIN caddy_items i ON i.caddy_id = c.id
                LEFT JOIN (%s) b ON b.book_id = i.book_id
                WHERE c.client_id = ? AND c.payed = FALSE
                ORDER BY i.id
                """.formatted(JdbcBookRepository.SELECT_BOOKS);

        Connection con = null;
        try {
            con = database.getConnection();
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, clientId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    Client client = new Client(clientId, rs.getString("client_last_name"),
                            rs.getString("client_first_name"), rs.getString("client_email"));
                    Caddy cart = new Caddy(rs.getInt("cart_id"), client,
                            rs.getTimestamp("date").toLocalDateTime(), rs.getBigDecimal("amount"),
                            false, new ArrayList<>());
                    do {
                        if (rs.getInt("cart_id") != cart.getId()) {
                            throw new ConflictException("Plusieurs paniers actifs pour ce client");
                        }
                        int itemId = rs.getInt("item_id");
                        if (!rs.wasNull()) {
                            cart.getItems().add(new CaddyItem(itemId, JdbcBookRepository.mapBook(rs),
                                    rs.getInt("quantity")));
                        }
                    } while (rs.next());
                    return Optional.of(cart);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la lecture du panier", e);
        } finally {
            database.releaseConnection(con);
        }
    }

    @Override
    public ItemResult addItem(int clientId, int bookId, int quantity) {
        return modifyItem(clientId, bookId, quantity, Operation.ADD);
    }

    @Override
    public ItemResult updateItem(int clientId, int bookId, int quantity) {
        return modifyItem(clientId, bookId, quantity, Operation.UPDATE);
    }

    @Override
    public ItemResult removeItem(int clientId, int bookId) {
        return modifyItem(clientId, bookId, 0, Operation.REMOVE);
    }

    private enum Operation { ADD, UPDATE, REMOVE }

    private ItemResult modifyItem(int clientId, int bookId, int quantity, Operation operation) {
        if (operation != Operation.REMOVE && quantity <= 0) {
            return ItemResult.INVALID_QUANTITY;
        }
        Connection con = null;
        try {
            con = database.getConnection();
            con.setAutoCommit(false);
            try {
                ItemResult result = applyChange(con, clientId, bookId, quantity, operation);
                if (result == ItemResult.SUCCESS) {
                    con.commit();
                } else {
                    // Un premier ajout refusé doit aussi annuler la création du panier.
                    con.rollback();
                }
                return result;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la modification du panier", e);
        } finally {
            database.releaseConnection(con);
        }
    }

    private ItemResult applyChange(Connection con, int clientId, int bookId, int quantity,
                                   Operation operation) throws SQLException {
        Integer cartId = lockCart(con, clientId);
        if (cartId == null) {
            if (operation != Operation.ADD) {
                return ItemResult.ITEM_NOT_FOUND;
            }
            cartId = createCart(con, clientId);
        }
        int current = itemQuantity(con, cartId, bookId);
        if (operation == Operation.ADD) {
            if (quantity > Integer.MAX_VALUE - current) {
                return ItemResult.INVALID_QUANTITY;
            }
            quantity += current;
        } else if (current == 0) {
            return ItemResult.ITEM_NOT_FOUND;
        }
        return changeQuantity(con, cartId, bookId, current, quantity);
    }

    private int itemQuantity(Connection con, int cartId, int bookId) throws SQLException {
        String sql = "SELECT quantity FROM caddy_items WHERE caddy_id = ? AND book_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cartId);
            ps.setInt(2, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("quantity") : 0;
            }
        }
    }

    private ItemResult changeQuantity(Connection con, int cartId, int bookId, int current, int target)
            throws SQLException {
        // Seule la différence est réservée ou rendue au stock.
        int delta = target - current;
        if (delta != 0) {
            String updateStock = """
                    UPDATE books SET stock_quantity = stock_quantity - ?
                    WHERE id = ? AND stock_quantity >= ?
                    """;
            int changed;
            try (PreparedStatement ps = con.prepareStatement(updateStock)) {
                ps.setInt(1, delta);
                ps.setInt(2, bookId);
                ps.setInt(3, delta);
                changed = ps.executeUpdate();
            }
            if (changed == 0) {
                try (PreparedStatement ps = con.prepareStatement("SELECT id FROM books WHERE id = ?")) {
                    ps.setInt(1, bookId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            return ItemResult.BOOK_NOT_FOUND;
                        }
                    }
                }
                return ItemResult.INSUFFICIENT_STOCK;
            }
        }

        if (target == 0) {
            String deleteItem = "DELETE FROM caddy_items WHERE caddy_id = ? AND book_id = ?";
            try (PreparedStatement ps = con.prepareStatement(deleteItem)) {
                ps.setInt(1, cartId);
                ps.setInt(2, bookId);
                ps.executeUpdate();
            }
        } else if (current == 0) {
            String insertItem = "INSERT INTO caddy_items (caddy_id, book_id, quantity) VALUES (?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(insertItem)) {
                ps.setInt(1, cartId);
                ps.setInt(2, bookId);
                ps.setInt(3, target);
                ps.executeUpdate();
            }
        } else {
            String updateItem = "UPDATE caddy_items SET quantity = ? WHERE caddy_id = ? AND book_id = ?";
            try (PreparedStatement ps = con.prepareStatement(updateItem)) {
                ps.setInt(1, target);
                ps.setInt(2, cartId);
                ps.setInt(3, bookId);
                ps.executeUpdate();
            }
        }
        updateAmount(con, cartId);
        return ItemResult.SUCCESS;
    }

    private void updateAmount(Connection con, int cartId) throws SQLException {
        String sql = """
                UPDATE caddies SET amount = (
                    SELECT COALESCE(SUM(i.quantity * b.price), 0)
                    FROM caddy_items i JOIN books b ON b.id = i.book_id
                    WHERE i.caddy_id = ?
                ) WHERE id = ?
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cartId);
            ps.setInt(2, cartId);
            ps.executeUpdate();
        }
    }

    @Override
    public void clear(int clientId) {
        Connection con = null;
        try {
            con = database.getConnection();
            con.setAutoCommit(false);
            try {
                Integer cartId = lockCart(con, clientId);
                if (cartId != null) {
                    String restoreStock = """
                            UPDATE books b JOIN caddy_items i ON i.book_id = b.id
                            SET b.stock_quantity = b.stock_quantity + i.quantity WHERE i.caddy_id = ?
                            """;
                    try (PreparedStatement ps = con.prepareStatement(restoreStock)) {
                        ps.setInt(1, cartId);
                        ps.executeUpdate();
                    }

                    String deleteItems = "DELETE FROM caddy_items WHERE caddy_id = ?";
                    try (PreparedStatement ps = con.prepareStatement(deleteItems)) {
                        ps.setInt(1, cartId);
                        ps.executeUpdate();
                    }

                    String deleteCart = "DELETE FROM caddies WHERE id = ?";
                    try (PreparedStatement ps = con.prepareStatement(deleteCart)) {
                        ps.setInt(1, cartId);
                        ps.executeUpdate();
                    }
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la modification du panier", e);
        } finally {
            database.releaseConnection(con);
        }
    }

    @Override
    public boolean purchase(int clientId) {
        Connection con = null;
        try {
            con = database.getConnection();
            con.setAutoCommit(false);
            try {
                Integer cartId = lockCart(con, clientId);
                if (cartId == null) {
                    con.rollback();
                    return false;
                }
                updateAmount(con, cartId);
                String payCart = """
                        UPDATE caddies SET payed = TRUE WHERE id = ? AND payed = FALSE
                        AND EXISTS (SELECT 1 FROM caddy_items WHERE caddy_id = ?)
                        """;
                int changed;
                try (PreparedStatement ps = con.prepareStatement(payCart)) {
                    ps.setInt(1, cartId);
                    ps.setInt(2, cartId);
                    changed = ps.executeUpdate();
                }
                if (changed == 0) {
                    con.rollback();
                    return false;
                }
                con.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la modification du panier", e);
        } finally {
            database.releaseConnection(con);
        }
    }

    private int createCart(Connection con, int clientId) throws SQLException {
        String sql = "INSERT INTO caddies (client_id, date, amount, payed) VALUES (?, NOW(), 0, FALSE)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, clientId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Identifiant du panier manquant");
                }
                return keys.getInt(1);
            }
        }
    }

    private Integer lockCart(Connection con, int clientId) throws SQLException {
        // Verrouiller le client sérialise aussi deux premiers ajouts simultanés.
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM clients WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException("Client introuvable");
                }
            }
        }
        String sql = "SELECT id FROM caddies WHERE client_id = ? AND payed = FALSE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                int id = rs.getInt("id");
                if (rs.next()) {
                    throw new ConflictException("Plusieurs paniers actifs pour ce client");
                }
                return id;
            }
        }
    }
}
