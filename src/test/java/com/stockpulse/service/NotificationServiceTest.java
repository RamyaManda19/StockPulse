package com.stockpulse.service;

import com.stockpulse.model.Notification;
import com.stockpulse.model.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class NotificationServiceTest {

    private final NotificationService service = new NotificationService();

    private Product sampleProduct(String name, int quantity, int threshold) {
        Product p = new Product();
        p.setId(1);
        p.setName(name);
        p.setSku("TEST-001");
        p.setCategory("Electronics");
        p.setPrice(new BigDecimal("100.00"));
        p.setQuantity(quantity);
        p.setThreshold(threshold);
        return p;
    }

    @Test
    void testInStockStatusProducesNoAlert() {
        Product laptop = sampleProduct("Laptop", 25, 10);
        assertEquals("IN_STOCK", laptop.getStockStatus());
        assertNull(service.buildAlertNotification(laptop));
    }

    @Test
    void testLowStockStatusProducesWarningAlert() {
        Product mouse = sampleProduct("Mouse", 5, 10);
        assertEquals("LOW_STOCK", mouse.getStockStatus());

        Notification alert = service.buildAlertNotification(mouse);
        assertNotNull(alert);
        assertEquals("LOW_STOCK", alert.getNotificationType());
        assertEquals("Warning! Mouse stock is running low. Available quantity: 5. Threshold: 10.", alert.getMessage());
    }

    @Test
    void testOutOfStockStatusProducesCriticalAlert() {
        Product keyboard = sampleProduct("Keyboard", 0, 10);
        assertEquals("OUT_OF_STOCK", keyboard.getStockStatus());

        Notification alert = service.buildAlertNotification(keyboard);
        assertNotNull(alert);
        assertEquals("OUT_OF_STOCK", alert.getNotificationType());
        assertEquals("Alert! Keyboard is out of stock. Please restock immediately.", alert.getMessage());
    }

    @Test
    void testBoundaryThresholdTriggersLowStock() {
        Product item = sampleProduct("Monitor", 10, 10);
        assertEquals("LOW_STOCK", item.getStockStatus());
        Notification alert = service.buildAlertNotification(item);
        assertNotNull(alert);
        assertEquals("LOW_STOCK", alert.getNotificationType());
    }
}
