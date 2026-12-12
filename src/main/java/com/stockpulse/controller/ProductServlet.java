package com.stockpulse.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.stockpulse.model.Product;
import com.stockpulse.service.ProductService;
import com.stockpulse.service.ServiceException;
import com.stockpulse.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST-style Servlet controller for Product CRUD, search, filter, and sorting.
 * Endpoint: /api/products
 */
@WebServlet("/api/products")
public class ProductServlet extends HttpServlet {

    private ProductService productService;

    @Override
    public void init() {
        this.productService = new ProductService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String idParam = req.getParameter("id");
            if (idParam != null && !idParam.isBlank()) {
                int id = parsePositiveInt(idParam, "Invalid product ID format.");
                Product product = productService.getProductById(id);
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, null, product);
                return;
            }

            String search = req.getParameter("search");
            String category = req.getParameter("category");
            String status = req.getParameter("status");
            String sortBy = req.getParameter("sortBy");
            String sortDir = req.getParameter("sortDir");

            List<Product> products = productService.getProducts(search, category, status, sortBy, sortDir);
            List<String> categories = productService.getAllCategories();

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("products", products);
            data.put("categories", categories);
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, null, data);
        } catch (ServiceException e) {
            JsonUtil.writeError(resp, e.getStatusCode(), e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Database error in ProductServlet.doGet", e);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to retrieve products right now.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Product input = JsonUtil.readJson(req, Product.class);
            Map<String, Object> result = productService.createProduct(input);
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_CREATED, "Product added successfully.", result);
        } catch (JsonProcessingException e) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid JSON request format. Please check numeric fields.");
        } catch (ServiceException e) {
            JsonUtil.writeError(resp, e.getStatusCode(), e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Database error in ProductServlet.doPost", e);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to save product right now.");
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            int id = parsePositiveInt(req.getParameter("id"), "Product ID query parameter is required.");
            Product input = JsonUtil.readJson(req, Product.class);
            Map<String, Object> result = productService.updateProduct(id, input);
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, "Product updated successfully.", result);
        } catch (JsonProcessingException e) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid JSON request format. Please check numeric fields.");
        } catch (ServiceException e) {
            JsonUtil.writeError(resp, e.getStatusCode(), e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Database error in ProductServlet.doPut", e);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to update product right now.");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            int id = parsePositiveInt(req.getParameter("id"), "Product ID query parameter is required.");
            productService.deleteProduct(id);
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, "Product deleted successfully.", null);
        } catch (ServiceException e) {
            JsonUtil.writeError(resp, e.getStatusCode(), e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Database error in ProductServlet.doDelete", e);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to delete product right now.");
        }
    }

    private int parsePositiveInt(String raw, String errorMessage) {
        if (raw == null || raw.isBlank()) {
            throw new ServiceException(400, errorMessage);
        }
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
}
