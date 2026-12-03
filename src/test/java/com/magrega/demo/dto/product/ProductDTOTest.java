package com.magrega.demo.dto.product;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ProductDTOTest {

    private ProductDTO productDTO;

    @BeforeEach
    void setUp() {
        productDTO = new ProductDTO();
    }

    @Test
    void testSetAndGetBrand() {
        productDTO.setBrand("Samsung");
        assertEquals("Samsung", productDTO.getBrand());
    }

    @Test
    void testSetAndGetName() {
        productDTO.setName("Galaxy S25");
        assertEquals("Galaxy S25", productDTO.getName());
    }

    @Test
    void testSetAndGetDescription() {
        productDTO.setDescription("Flagship smartphone with AI features");
        assertEquals("Flagship smartphone with AI features", productDTO.getDescription());
    }

    @Test
    void testSetAndGetCategoryIds() {
        productDTO.setCategoryIds(Set.of(4, 7));
        assertEquals(Set.of(4, 7), productDTO.getCategoryIds());
    }

    @Test
    void testSetAndGetPrice() {
        productDTO.setPrice(new BigDecimal("89999.00"));
        assertEquals(new BigDecimal("89999.00"), productDTO.getPrice());
    }

    @Test
    void testSetAndGetCompareAtPrice() {
        productDTO.setCompareAtPrice(new BigDecimal("99999.00"));
        assertEquals(new BigDecimal("99999.00"), productDTO.getCompareAtPrice());
    }

    @Test
    void testSetAndGetReleaseDate() {
        Date date = new Date();
        productDTO.setReleaseDate(date);
        assertEquals(date, productDTO.getReleaseDate());
    }

    @Test
    void testSetAndGetImageUrl() {
        productDTO.setImageUrl("http://img/s25.png");
        assertEquals("http://img/s25.png", productDTO.getImageUrl());
    }

    @Test
    void testSetAndGetReviewCountAndRating() {
        productDTO.setReviewCount(12);
        productDTO.setRating(new BigDecimal("4.3"));
        assertEquals(12, productDTO.getReviewCount());
        assertEquals(new BigDecimal("4.3"), productDTO.getRating());
    }

    @Test
    void testAvailableDefaultIsFalse() {
        assertFalse(productDTO.getIsAvailable());
    }

    @Test
    void testSetAvailableToTrue() {
        productDTO.setIsAvailable(true);
        assertTrue(productDTO.getIsAvailable());
    }

    @Test
    void testSetAvailableToFalse() {
        productDTO.setIsAvailable(true);
        productDTO.setIsAvailable(false);
        assertFalse(productDTO.getIsAvailable());
    }

    @Test
    void testQuantityDefaultIsZero() {
        assertEquals(0, productDTO.getQuantity());
    }

    @Test
    void testSetAndGetQuantity() {
        productDTO.setQuantity(150);
        assertEquals(150, productDTO.getQuantity());
    }

    @Test
    void testNullableFieldsDefaultToNull() {
        assertNull(productDTO.getBrand());
        assertNull(productDTO.getName());
        assertNull(productDTO.getDescription());
        assertNull(productDTO.getPrice());
        assertNull(productDTO.getReleaseDate());
        assertNull(productDTO.getCategoryIds());
        assertNull(productDTO.getImageUrl());
        assertNull(productDTO.getCompareAtPrice());
        assertNull(productDTO.getReviewCount());
        assertNull(productDTO.getRating());
    }

    @Test
    void testEqualsAndHashCode() {
        Date date = new Date(0);

        ProductDTO dto1 = new ProductDTO();
        dto1.setBrand("Apple");
        dto1.setName("iPhone 16");
        dto1.setPrice(new BigDecimal("120000.00"));
        dto1.setIsAvailable(true);
        dto1.setQuantity(50);
        dto1.setReleaseDate(date);
        dto1.setCategoryIds(Set.of(1, 2));

        ProductDTO dto2 = new ProductDTO();
        dto2.setBrand("Apple");
        dto2.setName("iPhone 16");
        dto2.setPrice(new BigDecimal("120000.00"));
        dto2.setIsAvailable(true);
        dto2.setQuantity(50);
        dto2.setReleaseDate(date);
        dto2.setCategoryIds(Set.of(1, 2));

        assertEquals(dto1, dto2);
        assertEquals(dto1.hashCode(), dto2.hashCode());
    }

    @Test
    void testNotEqualWhenPriceDiffers() {
        ProductDTO dto1 = new ProductDTO();
        dto1.setPrice(new BigDecimal("100.00"));

        ProductDTO dto2 = new ProductDTO();
        dto2.setPrice(new BigDecimal("200.00"));

        assertNotEquals(dto1, dto2);
    }

    @Test
    void testNotEqualWhenCategoryIdsDiffer() {
        ProductDTO dto1 = new ProductDTO();
        dto1.setCategoryIds(Set.of(1));

        ProductDTO dto2 = new ProductDTO();
        dto2.setCategoryIds(Set.of(2));

        assertNotEquals(dto1, dto2);
    }

    @Test
    void testToString() {
        productDTO.setBrand("Sony");
        productDTO.setName("WH-1000XM5");
        String result = productDTO.toString();
        assertTrue(result.contains("Sony"));
        assertTrue(result.contains("WH-1000XM5"));
    }
}