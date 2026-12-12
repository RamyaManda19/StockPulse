package com.stockpulse.controller;

import com.stockpulse.dao.NotificationDAO;
import com.stockpulse.dao.ProductDAO;
import com.stockpulse.dao.StockMovementDAO;
import com.stockpulse.model.Product;
import com.stockpulse.model.StockMovement;
import com.stockpulse.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Servlet controller for aggregated Dashboard and Reports analytics.
 * Endpoint: /api/dashboard
 */
@WebServlet("/api/dashboard")
public class DashboardServlet extends HttpServlet {

    private ProductDAO productDAO;
    private StockMovementDAO stockMovementDAO;
    private NotificationDAO notificationDAO;

    @Override
    public void init() {
        this.productDAO = new ProductDAO();
        this.stockMovementDAO = new StockMovementDAO();
        this.notificationDAO = new NotificationDAO();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            int totalProducts = productDAO.getTotalProducts();
            int totalStockUnits = productDAO.getTotalStock();
            BigDecimal totalInventoryValue = productDAO.getTotalInventoryValue();
            List<Product> lowStockProducts = productDAO.getLowStockProducts();
            List<Product> outOfStockProducts = productDAO.getOutOfStockProducts();
            List<Product> recentProducts = productDAO.getRecentProducts(5);
            List<StockMovement> recentMovements = stockMovementDAO.getRecentMovements(6);
            int unreadNotificationCount = notificationDAO.getUnreadCount();
            List<Map<String, Object>> categorySummary = productDAO.getCategorySummary();
            Map<String, Object> movementSummary = stockMovementDAO.getMovementSummary();

            int lowStockCount = lowStockProducts.size();
            int outOfStockCount = outOfStockProducts.size();
            int inStockCount = Math.max(0, totalProducts - lowStockCount - outOfStockCount);

            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("totalProducts", totalProducts);
            stats.put("totalStockUnits", totalStockUnits);
            stats.put("lowStockCount", lowStockCount);
            stats.put("outOfStockCount", outOfStockCount);
            stats.put("inStockCount", inStockCount);
            stats.put("totalInventoryValue", totalInventoryValue);
            stats.put("unreadNotificationCount", unreadNotificationCount);
            stats.put("recentProducts", recentProducts);
            stats.put("lowStockProducts", lowStockProducts);
            stats.put("outOfStockProducts", outOfStockProducts);
            stats.put("recentMovements", recentMovements);
            stats.put("categorySummary", categorySummary);
            stats.put("movementSummary", movementSummary);

            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, null, stats);
        } catch (SQLException e) {
            getServletContext().log("Database error in DashboardServlet.doGet", e);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load dashboard statistics.");
        }
    }
}
