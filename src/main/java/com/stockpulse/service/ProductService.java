package com.stockpulse.service;

import com.stockpulse.dao.ProductDAO;
import com.stockpulse.dao.StockMovementDAO;
import com.stockpulse.model.Notification;
import com.stockpulse.model.Product;
import com.stockpulse.model.StockMovement;
import com.stockpulse.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Business logic and validation for Product CRUD operations.
 */
public class ProductService {

    private final ProductDAO productDAO;
    private final StockMovementDAO stockMovementDAO;
    private final NotificationService notificationService;

    public ProductService() {
        this.productDAO = new ProductDAO();
        this.stockMovementDAO = new StockMovementDAO();
        this.notificationService = new NotificationService();
    }

    public List<Product> getProducts(String search, String category, String status, String sortBy, String sortDir) throws SQLException {
        return productDAO.filterProducts(search, category, status, sortBy, sortDir);
    }

    public Product getProductById(int id) throws SQLException {
        if (id <= 0) {
            throw new ServiceException(400, "Invalid product ID.");
        }
        Product product = productDAO.getProductById(id);
        if (product == null) {
            throw new ServiceException(404, "Product not found.");
        }
        return product;
    }

    public List<String> getAllCategories() throws SQLException {
        return productDAO.getAllCategories();
    }

    public Map<String, Object> createProduct(Product input) throws SQLException {
        validateProduct(input);

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (productDAO.existsBySku(conn, input.getSku(), null)) {
                    throw new ServiceException(409, "SKU '" + input.getSku() + "' already exists. Please use a unique SKU.");
                }

                Product created = productDAO.addProduct(conn, input);

                if (created.getQuantity() > 0) {
                    StockMovement initialMovement = new StockMovement();
                    initialMovement.setProductId(created.getId());
                    initialMovement.setMovementType("IN");
                    initialMovement.setQuantity(created.getQuantity());
                    initialMovement.setPreviousQuantity(0);
                    initialMovement.setNewQuantity(created.getQuantity());
                    stockMovementDAO.addStockMovement(conn, initialMovement);
                }

                Notification generatedNotification = notificationService.evaluateAndNotifyOnCreate(conn, created);
                conn.commit();

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("product", created);
                result.put("notification", generatedNotification);
                return result;
            } catch (ServiceException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public Map<String, Object> updateProduct(int id, Product input) throws SQLException {
        if (id <= 0) {
            throw new ServiceException(400, "Invalid product ID.");
        }
        validateProduct(input);
        input.setId(id);

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Product existing = productDAO.getProductByIdForUpdate(conn, id);
                if (existing == null) {
                    throw new ServiceException(404, "Product not found.");
                }

                if (productDAO.existsBySku(conn, input.getSku(), id)) {
                    throw new ServiceException(409, "SKU '" + input.getSku() + "' already exists. Please use a unique SKU.");
                }

                String previousStatus = existing.getStockStatus();
                int previousQuantity = existing.getQuantity();

                Product updated = productDAO.updateProduct(conn, input);
                if (updated == null) {
                    throw new ServiceException(404, "Product not found.");
                }

                if (updated.getQuantity() != previousQuantity) {
                    int diff = Math.abs(updated.getQuantity() - previousQuantity);
                    StockMovement movement = new StockMovement();
                    movement.setProductId(updated.getId());
                    movement.setMovementType(updated.getQuantity() > previousQuantity ? "IN" : "OUT");
                    movement.setQuantity(diff);
                    movement.setPreviousQuantity(previousQuantity);
                    movement.setNewQuantity(updated.getQuantity());
                    stockMovementDAO.addStockMovement(conn, movement);
                }

                Notification generatedNotification = notificationService.evaluateAndNotifyOnTransition(conn, previousStatus, updated);
                conn.commit();

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("product", updated);
                result.put("notification", generatedNotification);
                return result;
            } catch (ServiceException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void deleteProduct(int id) throws SQLException {
        if (id <= 0) {
            throw new ServiceException(400, "Invalid product ID.");
        }
        boolean deleted = productDAO.deleteProduct(id);
        if (!deleted) {
            throw new ServiceException(404, "Product not found.");
        }
    }

    private void validateProduct(Product product) {
        if (product == null) {
            throw new ServiceException(400, "Product payload is required.");
        }
        if (product.getName() == null || product.getName().trim().isEmpty()) {
            throw new ServiceException(400, "Product name is required.");
        }
        product.setName(product.getName().trim());
        if (product.getName().length() > 150) {
            throw new ServiceException(400, "Product name must not exceed 150 characters.");
        }

        if (product.getSku() == null || product.getSku().trim().isEmpty()) {
            throw new ServiceException(400, "SKU / Product Code is required.");
        }
        product.setSku(product.getSku().trim().toUpperCase());
        if (product.getSku().length() > 50) {
            throw new ServiceException(400, "SKU must not exceed 50 characters.");
        }

        if (product.getCategory() == null || product.getCategory().trim().isEmpty()) {
            product.setCategory("General");
        } else {
            product.setCategory(product.getCategory().trim());
            if (product.getCategory().length() > 100) {
                throw new ServiceException(400, "Category must not exceed 100 characters.");
            }
        }

        if (product.getDescription() != null) {
            product.setDescription(product.getDescription().trim());
        } else {
            product.setDescription("");
        }

        if (product.getPrice() == null || product.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(400, "Price must be zero or greater.");
        }
        if (product.getQuantity() < 0) {
            throw new ServiceException(400, "Quantity cannot be negative.");
        }
        if (product.getThreshold() < 0) {
            throw new ServiceException(400, "Threshold cannot be negative.");
        }
    }
}
