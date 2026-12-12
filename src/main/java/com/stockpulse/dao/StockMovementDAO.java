package com.stockpulse.dao;

import com.stockpulse.model.StockMovement;
import com.stockpulse.util.DBConnection;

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
 * Data Access Object for stock movement history records.
 */
public class StockMovementDAO {

    public StockMovement addStockMovement(StockMovement movement) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return addStockMovement(conn, movement);
        }
    }

    public StockMovement addStockMovement(Connection conn, StockMovement movement) throws SQLException {
        String sql = "INSERT INTO stock_movements (product_id, movement_type, quantity, previous_quantity, new_quantity) " +
                     "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, movement.getProductId());
            ps.setString(2, movement.getMovementType());
            ps.setInt(3, movement.getQuantity());
            ps.setInt(4, movement.getPreviousQuantity());
            ps.setInt(5, movement.getNewQuantity());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Creating stock movement failed, no rows affected.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    movement.setId(keys.getInt(1));
                }
            }
        }
        return movement;
    }

    public List<StockMovement> getAllMovements() throws SQLException {
        String sql = "SELECT sm.id, sm.product_id, p.name AS product_name, p.sku AS product_sku, " +
                     "sm.movement_type, sm.quantity, sm.previous_quantity, sm.new_quantity, sm.created_at " +
                     "FROM stock_movements sm " +
                     "JOIN products p ON sm.product_id = p.id " +
                     "ORDER BY sm.created_at DESC, sm.id DESC";
        List<StockMovement> movements = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                movements.add(mapRow(rs));
            }
        }
        return movements;
    }

    public List<StockMovement> getRecentMovements(int limit) throws SQLException {
        String sql = "SELECT sm.id, sm.product_id, p.name AS product_name, p.sku AS product_sku, " +
                     "sm.movement_type, sm.quantity, sm.previous_quantity, sm.new_quantity, sm.created_at " +
                     "FROM stock_movements sm " +
                     "JOIN products p ON sm.product_id = p.id " +
                     "ORDER BY sm.created_at DESC, sm.id DESC LIMIT ?";
        List<StockMovement> movements = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    movements.add(mapRow(rs));
                }
            }
        }
        return movements;
    }

    public List<StockMovement> getMovementsByProductId(int productId) throws SQLException {
        String sql = "SELECT sm.id, sm.product_id, p.name AS product_name, p.sku AS product_sku, " +
                     "sm.movement_type, sm.quantity, sm.previous_quantity, sm.new_quantity, sm.created_at " +
                     "FROM stock_movements sm " +
                     "JOIN products p ON sm.product_id = p.id " +
                     "WHERE sm.product_id = ? " +
                     "ORDER BY sm.created_at DESC, sm.id DESC";
        List<StockMovement> movements = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    movements.add(mapRow(rs));
                }
            }
        }
        return movements;
    }

    public Map<String, Object> getMovementSummary() throws SQLException {
        String sql = "SELECT " +
                     "COUNT(*) AS total_movements, " +
                     "COALESCE(SUM(CASE WHEN movement_type = 'IN' THEN 1 ELSE 0 END), 0) AS in_count, " +
                     "COALESCE(SUM(CASE WHEN movement_type = 'OUT' THEN 1 ELSE 0 END), 0) AS out_count, " +
                     "COALESCE(SUM(CASE WHEN movement_type = 'IN' THEN quantity ELSE 0 END), 0) AS total_in_units, " +
                     "COALESCE(SUM(CASE WHEN movement_type = 'OUT' THEN quantity ELSE 0 END), 0) AS total_out_units " +
                     "FROM stock_movements";
        Map<String, Object> summary = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                summary.put("totalMovements", rs.getInt("total_movements"));
                summary.put("inCount", rs.getInt("in_count"));
                summary.put("outCount", rs.getInt("out_count"));
                summary.put("totalInUnits", rs.getInt("total_in_units"));
                summary.put("totalOutUnits", rs.getInt("total_out_units"));
            }
        }
        return summary;
    }

    private StockMovement mapRow(ResultSet rs) throws SQLException {
        StockMovement movement = new StockMovement();
        movement.setId(rs.getInt("id"));
        movement.setProductId(rs.getInt("product_id"));
        movement.setProductName(rs.getString("product_name"));
        movement.setProductSku(rs.getString("product_sku"));
        movement.setMovementType(rs.getString("movement_type"));
        movement.setQuantity(rs.getInt("quantity"));
        movement.setPreviousQuantity(rs.getInt("previous_quantity"));
        movement.setNewQuantity(rs.getInt("new_quantity"));
        movement.setCreatedAt(rs.getTimestamp("created_at"));
        return movement;
    }
}
