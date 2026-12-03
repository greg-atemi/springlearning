package com.magrega.demo.controller;

import com.magrega.demo.dto.review.ReviewsResponse;
import com.magrega.demo.filter.JwtAuthFilter;
import com.magrega.demo.service.JwtService;
import com.magrega.demo.service.ReviewService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(ReviewController.class)
class ReviewControllerTest {

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private JwtAuthFilter jwtAuthFilter;

    @MockitoBean
    private ReviewService reviewService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void GET_productReviews_ShouldReturn200_WithSummaryAndEmptyList() throws Exception {
        when(reviewService.getForProduct(1))
                .thenReturn(new ReviewsResponse(0.0, 0L, List.of()));

        mockMvc.perform(get("/api/products/1/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(0.0))
                .andExpect(jsonPath("$.reviewCount").value(0))
                .andExpect(jsonPath("$.reviews").isArray())
                .andExpect(jsonPath("$.reviews").isEmpty());
    }

    @Test
    void GET_productReviews_ShouldReturnAverageAndCount() throws Exception {
        when(reviewService.getForProduct(1))
                .thenReturn(new ReviewsResponse(4.3, 12L, List.of()));

        mockMvc.perform(get("/api/products/1/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(4.3))
                .andExpect(jsonPath("$.reviewCount").value(12));
    }

    @Test
    void GET_productReviews_ShouldPassProductIdFromPathToService() throws Exception {
        when(reviewService.getForProduct(42))
                .thenReturn(new ReviewsResponse(0.0, 0L, List.of()));

        mockMvc.perform(get("/api/products/42/reviews"))
                .andExpect(status().isOk());

        verify(reviewService).getForProduct(42);
    }

    @Test
    void GET_productReviews_ShouldReturn404_WhenProductNotFound() throws Exception {
        when(reviewService.getForProduct(99))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        mockMvc.perform(get("/api/products/99/reviews"))
                .andExpect(status().isNotFound());
    }

    @Test
    void GET_productReviews_ShouldReturn400_WhenProductIdIsNotANumber() throws Exception {
        mockMvc.perform(get("/api/products/abc/reviews"))
                .andExpect(status().isBadRequest());
    }
}