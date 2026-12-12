package com.stockpulse.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.stockpulse.model.StockMovement;
import com.stockpulse.service.ServiceException;
import com.stockpulse.service.StockService;
import com.stockpulse.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Servlet controller for Stock IN / Stock OUT operations and movement history.
 * Endpoint: /api/stock
 */
@WebServlet("/api/stock")
public class StockServlet extends HttpServlet {

    private StockService stockService;

    @Override
    public void init() {
        this.stockService = new StockService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String productIdParam = req.getParameter("productId");
            List<StockMovement> movements;
            if (productIdParam != null && !productIdParam.isBlank()) {
                int productId = parsePositiveInt(productIdParam, "Invalid product ID.");
                movements = stockService.getMovementsByProductId(productId);
            } else {
                movements = stockService.getAllMovements();
            }
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, null, movements);
        } catch (ServiceException e) {
            JsonUtil.writeError(resp, e.getStatusCode(), e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Database error in StockServlet.doGet", e);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load stock movement history.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            StockRequest requestBody = JsonUtil.readJson(req, StockRequest.class);
            if (requestBody == null) {
                throw new ServiceException(400, "Stock adjustment payload is required.");
            }
            Map<String, Object> result = stockService.processStockMovement(
                    requestBody.getProductId(),
                    requestBody.getMovementType(),
                    requestBody.getQuantity()
            );
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, "Stock updated successfully", result);
        } catch (JsonProcessingException e) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid JSON payload for stock movement.");
        } catch (ServiceException e) {
            JsonUtil.writeError(resp, e.getStatusCode(), e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Database error in StockServlet.doPost", e);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to update stock right now.");
        }
    }

    private int parsePositiveInt(String raw, String errorMessage) {
        try {
            int value = Integer.parseInt(raw.trim());
            if (value <= 0) {
                throw new ServiceException(400, errorMessage);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ServiceException(400, errorMessage);
        }
    }

    /**
     * Request DTO for Stock IN / Stock OUT JSON payloads.
     */
    public static class StockRequest {
        private int productId;
        private String movementType;
        private int quantity;

        public int getProductId() {
            return productId;
        }

        public void setProductId(int productId) {
            this.productId = productId;
        }

        public String getMovementType() {
            return movementType;
        }

        public void setMovementType(String movementType) {
            this.movementType = movementType;
        }

        public int getQuantity() {
            return quantity;
        }

        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }
    }
}
