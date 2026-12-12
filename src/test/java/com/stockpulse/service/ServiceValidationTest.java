package com.stockpulse.service;

import com.stockpulse.model.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServiceValidationTest {

    private final ProductService productService = new ProductService();
    private final StockService stockService = new StockService();

    private Product validProduct() {
        Product p = new Product();
        p.setName("Laptop");
        p.setSku("LAP001");
        p.setCategory("Electronics");
        p.setPrice(new BigDecimal("45000.00"));
        p.setQuantity(25);
        p.setThreshold(10);
        return p;
    }

    @Test
    void rejectBlankProductName() {
        Product p = validProduct();
        p.setName("   ");
        ServiceException ex = assertThrows(ServiceException.class, () -> productService.createProduct(p));
        assertEquals(400, ex.getStatusCode());
    }

    @Test
    void rejectBlankSku() {
        Product p = validProduct();
        p.setSku("");
        ServiceException ex = assertThrows(ServiceException.class, () -> productService.createProduct(p));
        assertEquals(400, ex.getStatusCode());
    }

    @Test
    void rejectNegativePrice() {
        Product p = validProduct();
        p.setPrice(new BigDecimal("-1.00"));
        ServiceException ex = assertThrows(ServiceException.class, () -> productService.createProduct(p));
        assertEquals(400, ex.getStatusCode());
    }

    @Test
    void rejectNegativeQuantity() {
        Product p = validProduct();
        p.setQuantity(-5);
        ServiceException ex = assertThrows(ServiceException.class, () -> productService.createProduct(p));
        assertEquals(400, ex.getStatusCode());
    }

    @Test
    void rejectNegativeThreshold() {
        Product p = validProduct();
        p.setThreshold(-1);
        ServiceException ex = assertThrows(ServiceException.class, () -> productService.createProduct(p));
        assertEquals(400, ex.getStatusCode());
    }

    @Test
    void rejectInvalidStockMovementType() {
        ServiceException ex = assertThrows(ServiceException.class,
                () -> stockService.processStockMovement(1, "ADJUST", 5));
        assertEquals(400, ex.getStatusCode());
    }

    @Test
    void rejectZeroOrNegativeStockMovementQuantity() {
        ServiceException exZero = assertThrows(ServiceException.class,
                () -> stockService.processStockMovement(1, "OUT", 0));
        assertEquals(400, exZero.getStatusCode());

        ServiceException exNeg = assertThrows(ServiceException.class,
                () -> stockService.processStockMovement(1, "IN", -3));
        assertEquals(400, exNeg.getStatusCode());
    }
}
