package com.magrega.demo.dto.review;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CreateReviewDTOTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDownValidator() {
        factory.close();
    }

    // ---------- accessors ----------

    @Test
    void testAccessors() {
        CreateReviewDTO dto = new CreateReviewDTO(5, "Excellent product, highly recommend!", true);

        assertEquals(5, dto.rating());
        assertEquals("Excellent product, highly recommend!", dto.comment());
        assertTrue(dto.anonymous());
    }

    @Test
    void testNullRatingAndCommentAreAllowedByConstructor() {
        CreateReviewDTO dto = new CreateReviewDTO(null, null, false);

        assertNull(dto.rating());
        assertNull(dto.comment());
        assertFalse(dto.anonymous());
    }

    @Test
    void testEmptyComment() {
        CreateReviewDTO dto = new CreateReviewDTO(3, "", false);
        assertEquals("", dto.comment());
    }

    // ---------- validation: rating ----------

    @Test
    void testValidDtoHasNoViolations() {
        assertTrue(validator.validate(new CreateReviewDTO(4, "Nice", false)).isEmpty());
    }

    @Test
    void testRatingBoundaryMinimumIsValid() {
        assertTrue(validator.validate(new CreateReviewDTO(1, "ok", false)).isEmpty());
    }

    @Test
    void testRatingBoundaryMaximumIsValid() {
        assertTrue(validator.validate(new CreateReviewDTO(5, "ok", false)).isEmpty());
    }

    @Test
    void testRatingBelowMinimumIsInvalid() {
        Set<ConstraintViolation<CreateReviewDTO>> violations =
                validator.validate(new CreateReviewDTO(0, "ok", false));

        assertEquals(1, violations.size());
        assertEquals("rating", violations.iterator().next().getPropertyPath().toString());
    }

    @Test
    void testRatingAboveMaximumIsInvalid() {
        Set<ConstraintViolation<CreateReviewDTO>> violations =
                validator.validate(new CreateReviewDTO(6, "ok", false));

        assertEquals(1, violations.size());
        assertEquals("rating", violations.iterator().next().getPropertyPath().toString());
    }

    @Test
    void testNullRatingIsInvalid() {
        Set<ConstraintViolation<CreateReviewDTO>> violations =
                validator.validate(new CreateReviewDTO(null, "ok", false));

        assertEquals(1, violations.size());
        assertEquals("rating", violations.iterator().next().getPropertyPath().toString());
    }

    // ---------- validation: comment ----------

    @Test
    void testNullCommentIsValid() {
        assertTrue(validator.validate(new CreateReviewDTO(4, null, false)).isEmpty());
    }

    @Test
    void testCommentAtMaxLengthIsValid() {
        assertTrue(validator.validate(new CreateReviewDTO(4, "A".repeat(2000), false)).isEmpty());
    }

    @Test
    void testCommentOverMaxLengthIsInvalid() {
        Set<ConstraintViolation<CreateReviewDTO>> violations =
                validator.validate(new CreateReviewDTO(4, "A".repeat(2001), false));

        assertEquals(1, violations.size());
        assertEquals("comment", violations.iterator().next().getPropertyPath().toString());
    }

    // ---------- equals / hashCode / toString ----------

    @Test
    void testEqualsAndHashCode() {
        CreateReviewDTO dto1 = new CreateReviewDTO(4, "Great!", false);
        CreateReviewDTO dto2 = new CreateReviewDTO(4, "Great!", false);

        assertEquals(dto1, dto2);
        assertEquals(dto1.hashCode(), dto2.hashCode());
    }

    @Test
    void testNotEqualWhenRatingDiffers() {
        assertNotEquals(
                new CreateReviewDTO(3, "Good", false),
                new CreateReviewDTO(5, "Good", false));
    }

    @Test
    void testNotEqualWhenCommentDiffers() {
        assertNotEquals(
                new CreateReviewDTO(4, "Good", false),
                new CreateReviewDTO(4, "Bad", false));
    }

    @Test
    void testNotEqualWhenAnonymousDiffers() {
        assertNotEquals(
                new CreateReviewDTO(4, "Good", true),
                new CreateReviewDTO(4, "Good", false));
    }

    @Test
    void testToString() {
        String result = new CreateReviewDTO(5, "Fantastic!", true).toString();

        assertTrue(result.contains("rating=5"));
        assertTrue(result.contains("comment=Fantastic!"));
        assertTrue(result.contains("anonymous=true"));
    }
}