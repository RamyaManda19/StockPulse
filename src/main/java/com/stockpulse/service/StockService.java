package com.stockpulse.service;

import com.stockpulse.dao.ProductDAO;
import com.stockpulse.dao.StockMovementDAO;
import com.stockpulse.model.Notification;
import com.stockpulse.model.Product;
import com.stockpulse.model.StockMovement;
import com.stockpulse.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Transactional service for Stock IN / Stock OUT operations and movement history.
 */
public class StockService {

    private final ProductDAO productDAO;
    private final StockMovementDAO stockMovementDAO;
    private final NotificationService notificationService;

    public StockService() {
        this.productDAO = new ProductDAO();
        this.stockMovementDAO = new StockMovementDAO();
        this.notificationService = new NotificationService();
    }

    public Map<String, Object> processStockMovement(int productId, String movementType, int quantity) throws SQLException {
        if (productId <= 0) {
            throw new ServiceException(400, "Please select a valid product.");
        }
        if (movementType == null || movementType.trim().isEmpty()) {
            throw new ServiceException(400, "Movement type (IN or OUT) is required.");
        }
        String normalizedType = movementType.trim().toUpperCase();
        if (!"IN".equals(normalizedType) && !"OUT".equals(normalizedType)) {
            throw new ServiceException(400, "Movement type must be IN or OUT.");
        }
        if (quantity <= 0) {
            throw new ServiceException(400, "Quantity must be greater than zero.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Product product = productDAO.getProductByIdForUpdate(conn, productId);
                if (product == null) {
                    throw new ServiceException(404, "Product not found.");
                }

                int previousQuantity = product.getQuantity();
                String previousStatus = product.getStockStatus();
                int newQuantity;

                if ("IN".equals(normalizedType)) {
                    long sum = (long) previousQuantity + quantity;
                    if (sum > Integer.MAX_VALUE) {
                        throw new ServiceException(400, "Quantity exceeds maximum allowed inventory limit.");
                    }
                    newQuantity = (int) sum;
                } else {
                    if (quantity > previousQuantity) {
                        throw new ServiceException(
                                400,
                                "Insufficient stock for " + product.getName() +
                                ". Available: " + previousQuantity + ", Requested: " + quantity + "."
                        );
                    }
                    newQuantity = previousQuantity - quantity;
                }

                productDAO.updateQuantity(conn, productId, newQuantity);
                Product updatedProduct = productDAO.getProductById(conn, productId);

                StockMovement movement = new StockMovement();
                movement.setProductId(productId);
                movement.setProductName(updatedProduct.getName());
                movement.setProductSku(updatedProduct.getSku());
                movement.setMovementType(normalizedType);
                movement.setQuantity(quantity);
                movement.setPreviousQuantity(previousQuantity);
                movement.setNewQuantity(newQuantity);
                stockMovementDAO.addStockMovement(conn, movement);

                Notification generatedNotification =
                        notificationService.evaluateAndNotifyOnTransition(conn, previousStatus, updatedProduct);

                conn.commit();

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("product", updatedProduct);
                result.put("movement", movement);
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

    public List<StockMovement> getAllMovements() throws SQLException {
        return stockMovementDAO.getAllMovements();
    }

    public List<StockMovement> getMovementsByProductId(int productId) throws SQLException {
        if (productId <= 0) {
            throw new ServiceException(400, "Invalid product ID.");
        }
        return stockMovementDAO.getMovementsByProductId(productId);
    }
}
