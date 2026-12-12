package com.stockpulse.dao;

import com.stockpulse.model.Product;
import com.stockpulse.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for CRUD and aggregate queries on the products table.
 */
public class ProductDAO {

    public Product addProduct(Product product) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return addProduct(conn, product);
        }
    }

    public Product addProduct(Connection conn, Product product) throws SQLException {
        String sql = "INSERT INTO products (name, sku, category, description, price, quantity, threshold) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, product.getName());
            ps.setString(2, product.getSku());
            ps.setString(3, product.getCategory());
            ps.setString(4, product.getDescription());
            ps.setBigDecimal(5, product.getPrice());
            ps.setInt(6, product.getQuantity());
            ps.setInt(7, product.getThreshold());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Creating product failed, no rows affected.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    product.setId(keys.getInt(1));
                }
            }
        }
        return getProductById(conn, product.getId());
    }

    public List<Product> getAllProducts() throws SQLException {
        String sql = "SELECT id, name, sku, category, description, price, quantity, threshold, created_at, updated_at " +
                     "FROM products ORDER BY created_at DESC, id DESC";
        List<Product> products = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                products.add(mapRow(rs));
            }
        }
        return products;
    }

    public List<Product> filterProducts(String search, String category, String status, String sortBy, String sortDir) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id, name, sku, category, description, price, quantity, threshold, created_at, updated_at FROM products WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(name) LIKE ? OR LOWER(sku) LIKE ?)");
            String pattern = "%" + search.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
        }

        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category.trim())) {
            sql.append(" AND category = ?");
            params.add(category.trim());
        }

        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status.trim())) {
            String normalized = status.trim().toUpperCase();
            if ("OUT_OF_STOCK".equals(normalized)) {
                sql.append(" AND quantity = 0");
            } else if ("LOW_STOCK".equals(normalized)) {
                sql.append(" AND quantity > 0 AND quantity <= threshold");
            } else if ("IN_STOCK".equals(normalized)) {
                sql.append(" AND quantity > threshold");
            }
        }

        String orderColumn = resolveSortColumn(sortBy);
        String orderDirection = "desc".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
        sql.append(" ORDER BY ").append(orderColumn).append(" ").append(orderDirection).append(", id DESC");

        List<Product> products = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapRow(rs));
                }
            }
        }
        return products;
    }

    private String resolveSortColumn(String sortBy) {
        if (sortBy == null) {
            return "created_at";
        }
        return switch (sortBy.trim().toLowerCase()) {
            case "name" -> "name";
            case "price" -> "price";
            case "quantity" -> "quantity";
            case "created_at" -> "created_at";
            default -> "created_at";
        };
    }

    public Product getProductById(int id) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return getProductById(conn, id);
        }
    }

    public Product getProductById(Connection conn, int id) throws SQLException {
        String sql = "SELECT id, name, sku, category, description, price, quantity, threshold, created_at, updated_at " +
                     "FROM products WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    /**
     * Fetches and locks a product row using SELECT ... FOR UPDATE to prevent race conditions during stock changes.
     */
    public Product getProductByIdForUpdate(Connection conn, int id) throws SQLException {
        String sql = "SELECT id, name, sku, category, description, price, quantity, threshold, created_at, updated_at " +
                     "FROM products WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public boolean existsBySku(String sku, Integer excludeId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return existsBySku(conn, sku, excludeId);
        }
    }

    public boolean existsBySku(Connection conn, String sku, Integer excludeId) throws SQLException {
        String sql = excludeId == null
                ? "SELECT 1 FROM products WHERE LOWER(sku) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM products WHERE LOWER(sku) = LOWER(?) AND id <> ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sku);
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Product updateProduct(Product product) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return updateProduct(conn, product);
        }
    }

    public Product updateProduct(Connection conn, Product product) throws SQLException {
        String sql = "UPDATE products SET name = ?, sku = ?, category = ?, description = ?, " +
                     "price = ?, quantity = ?, threshold = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, product.getName());
            ps.setString(2, product.getSku());
            ps.setString(3, product.getCategory());
            ps.setString(4, product.getDescription());
            ps.setBigDecimal(5, product.getPrice());
            ps.setInt(6, product.getQuantity());
            ps.setInt(7, product.getThreshold());
            ps.setInt(8, product.getId());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                return null;
            }
        }
        return getProductById(conn, product.getId());
    }

    public boolean updateQuantity(Connection conn, int productId, int newQuantity) throws SQLException {
        String sql = "UPDATE products SET quantity = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, newQuantity);
            ps.setInt(2, productId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteProduct(int id) throws SQLException {
        String sql = "DELETE FROM products WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public List<Product> searchProducts(String query) throws SQLException {
        return filterProducts(query, null, null, "created_at", "desc");
    }

    public List<Product> getProductsByCategory(String category) throws SQLException {
        return filterProducts(null, category, null, "name", "asc");
    }

    public List<Product> getLowStockProducts() throws SQLException {
        String sql = "SELECT id, name, sku, category, description, price, quantity, threshold, created_at, updated_at " +
                     "FROM products WHERE quantity > 0 AND quantity <= threshold ORDER BY quantity ASC, name ASC";
        List<Product> products = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                products.add(mapRow(rs));
            }
        }
        return products;
    }

    public List<Product> getOutOfStockProducts() throws SQLException {
        String sql = "SELECT id, name, sku, category, description, price, quantity, threshold, created_at, updated_at " +
                     "FROM products WHERE quantity = 0 ORDER BY updated_at DESC, name ASC";
        List<Product> products = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                products.add(mapRow(rs));
            }
        }
        return products;
    }

    public List<Product> getRecentProducts(int limit) throws SQLException {
        String sql = "SELECT id, name, sku, category, description, price, quantity, threshold, created_at, updated_at " +
                     "FROM products ORDER BY created_at DESC, id DESC LIMIT ?";
        List<Product> products = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapRow(rs));
                }
            }
        }
        return products;
    }

    public int getTotalProducts() throws SQLException {
        String sql = "SELECT COUNT(*) FROM products";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int getTotalStock() throws SQLException {
        String sql = "SELECT COALESCE(SUM(quantity), 0) FROM products";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public BigDecimal getTotalInventoryValue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(price * quantity), 0.00) FROM products";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        }
    }

    public List<String> getAllCategories() throws SQLException {
        String sql = "SELECT DISTINCT category FROM products WHERE category IS NOT NULL AND category <> '' ORDER BY category ASC";
        List<String> categories = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(rs.getString(1));
            }
        }
        return categories;
    }

    public List<Map<String, Object>> getCategorySummary() throws SQLException {
        String sql = "SELECT category, COUNT(*) AS product_count, COALESCE(SUM(quantity), 0) AS total_units, " +
                     "COALESCE(SUM(price * quantity), 0.00) AS total_value " +
                     "FROM products GROUP BY category ORDER BY total_value DESC, category ASC";
        List<Map<String, Object>> summary = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("category", rs.getString("category"));
                row.put("productCount", rs.getInt("product_count"));
                row.put("totalUnits", rs.getInt("total_units"));
                row.put("totalValue", rs.getBigDecimal("total_value"));
                summary.add(row);
            }
        }
        return summary;
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        Product product = new Product();
        product.setId(rs.getInt("id"));
        product.setName(rs.getString("name"));
        product.setSku(rs.getString("sku"));
        product.setCategory(rs.getString("category"));
        product.setDescription(rs.getString("description"));
        product.setPrice(rs.getBigDecimal("price"));
        product.setQuantity(rs.getInt("quantity"));
        product.setThreshold(rs.getInt("threshold"));
        product.setCreatedAt(rs.getTimestamp("created_at"));
        product.setUpdatedAt(rs.getTimestamp("updated_at"));
        return product;
    }
}
