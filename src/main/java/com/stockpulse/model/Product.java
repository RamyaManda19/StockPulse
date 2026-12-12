package com.stockpulse.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * Represents an inventory product entity in StockPulse.
 */
public class Product {

    private int id;
    private String name;
    private String sku;
    private String category;
    private String description;
    private BigDecimal price;
    private int quantity;
    private int threshold;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public Product() {
    }

    public Product(int id, String name, String sku, String category, String description,
                   BigDecimal price, int quantity, int threshold, Timestamp createdAt, Timestamp updatedAt) {
        this.id = id;
        this.name = name;
        this.sku = sku;
        this.category = category;
        this.description = description;
        this.price = price;
        this.quantity = quantity;
        this.threshold = threshold;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * Computes stock status dynamically from quantity and threshold.
     *
     * @return OUT_OF_STOCK, LOW_STOCK, or IN_STOCK
     */
    public String getStockStatus() {
        if (quantity <= 0) {
            return "OUT_OF_STOCK";
        }
        if (quantity <= threshold) {
            return "LOW_STOCK";
        }
        return "IN_STOCK";
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getThreshold() {
        return threshold;
    }

    public void setThreshold(int threshold) {
        this.threshold = threshold;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}
