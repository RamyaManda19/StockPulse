package com.stockpulse.dao;

import com.stockpulse.model.Notification;
import com.stockpulse.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for automatic stock alert notifications.
 */
public class NotificationDAO {

    public Notification addNotification(Notification notification) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return addNotification(conn, notification);
        }
    }

    public Notification addNotification(Connection conn, Notification notification) throws SQLException {
        String sql = "INSERT INTO notifications (product_id, message, notification_type, is_read) " +
                     "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, notification.getProductId());
            ps.setString(2, notification.getMessage());
            ps.setString(3, notification.getNotificationType());
            ps.setBoolean(4, notification.isRead());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Creating notification failed, no rows affected.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    notification.setId(keys.getInt(1));
                }
            }
        }
        return notification;
    }

    public List<Notification> getAllNotifications() throws SQLException {
        String sql = "SELECT n.id, n.product_id, p.name AS product_name, p.sku AS product_sku, " +
                     "p.quantity AS current_quantity, p.threshold AS product_threshold, " +
                     "n.message, n.notification_type, n.is_read, n.created_at " +
                     "FROM notifications n " +
                     "JOIN products p ON n.product_id = p.id " +
                     "ORDER BY n.created_at DESC, n.id DESC";
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Notification> getUnreadNotifications() throws SQLException {
        String sql = "SELECT n.id, n.product_id, p.name AS product_name, p.sku AS product_sku, " +
                     "p.quantity AS current_quantity, p.threshold AS product_threshold, " +
                     "n.message, n.notification_type, n.is_read, n.created_at " +
                     "FROM notifications n " +
                     "JOIN products p ON n.product_id = p.id " +
                     "WHERE n.is_read = FALSE " +
                     "ORDER BY n.created_at DESC, n.id DESC";
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public int getUnreadCount() throws SQLException {
        String sql = "SELECT COUNT(*) FROM notifications WHERE is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public boolean markAsRead(int id) throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public int markAllAsRead() throws SQLException {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }

    private Notification mapRow(ResultSet rs) throws SQLException {
        Notification notification = new Notification();
        notification.setId(rs.getInt("id"));
        notification.setProductId(rs.getInt("product_id"));
        notification.setProductName(rs.getString("product_name"));
        notification.setProductSku(rs.getString("product_sku"));
        notification.setCurrentQuantity(rs.getInt("current_quantity"));
        notification.setProductThreshold(rs.getInt("product_threshold"));
        notification.setMessage(rs.getString("message"));
        notification.setNotificationType(rs.getString("notification_type"));
        notification.setRead(rs.getBoolean("is_read"));
        notification.setCreatedAt(rs.getTimestamp("created_at"));
        return notification;
    }
}
