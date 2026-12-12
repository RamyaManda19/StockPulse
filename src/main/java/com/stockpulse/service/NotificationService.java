package com.stockpulse.service;

import com.stockpulse.dao.NotificationDAO;
import com.stockpulse.model.Notification;
import com.stockpulse.model.Product;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Business logic for evaluating stock thresholds and managing notifications.
 */
public class NotificationService {

    private final NotificationDAO notificationDAO;

    public NotificationService() {
        this.notificationDAO = new NotificationDAO();
    }

    public NotificationService(NotificationDAO notificationDAO) {
        this.notificationDAO = notificationDAO;
    }

    /**
     * Generates a notification when a newly created product starts in LOW_STOCK or OUT_OF_STOCK state.
     */
    public Notification evaluateAndNotifyOnCreate(Connection conn, Product product) throws SQLException {
        return createAlertIfNeeded(conn, product);
    }

    /**
     * Generates a notification only on status transitions into LOW_STOCK or OUT_OF_STOCK,
     * preventing duplicate alerts on repeated reads or unchanged alert states while ensuring
     * re-alerting after restock.
     */
    public Notification evaluateAndNotifyOnTransition(Connection conn, String previousStatus, Product updatedProduct) throws SQLException {
        String newStatus = updatedProduct.getStockStatus();
        if (newStatus.equals(previousStatus)) {
            return null;
        }
        return createAlertIfNeeded(conn, updatedProduct);
    }

    /**
     * Builds the standardized alert notification message for LOW_STOCK or OUT_OF_STOCK.
     */
    public Notification buildAlertNotification(Product product) {
        String status = product.getStockStatus();
        if ("OUT_OF_STOCK".equals(status)) {
            Notification notification = new Notification();
            notification.setProductId(product.getId());
            notification.setNotificationType("OUT_OF_STOCK");
            notification.setMessage(String.format(
                    "Alert! %s is out of stock. Please restock immediately.",
                    product.getName()
            ));
            notification.setRead(false);
            return notification;
        }
        if ("LOW_STOCK".equals(status)) {
            Notification notification = new Notification();
            notification.setProductId(product.getId());
            notification.setNotificationType("LOW_STOCK");
            notification.setMessage(String.format(
                    "Warning! %s stock is running low. Available quantity: %d. Threshold: %d.",
                    product.getName(),
                    product.getQuantity(),
                    product.getThreshold()
            ));
            notification.setRead(false);
            return notification;
        }
        return null;
    }

    private Notification createAlertIfNeeded(Connection conn, Product product) throws SQLException {
        Notification notification = buildAlertNotification(product);
        if (notification == null) {
            return null;
        }
        return notificationDAO.addNotification(conn, notification);
    }

    public List<Notification> getAllNotifications() throws SQLException {
        return notificationDAO.getAllNotifications();
    }

    public List<Notification> getUnreadNotifications() throws SQLException {
        return notificationDAO.getUnreadNotifications();
    }

    public int getUnreadCount() throws SQLException {
        return notificationDAO.getUnreadCount();
    }

    public void markAsRead(int id) throws SQLException {
        if (id <= 0) {
            throw new ServiceException(400, "Invalid notification ID.");
        }
        boolean updated = notificationDAO.markAsRead(id);
        if (!updated) {
            throw new ServiceException(404, "Notification not found.");
        }
    }

    public int markAllAsRead() throws SQLException {
        return notificationDAO.markAllAsRead();
    }
}
