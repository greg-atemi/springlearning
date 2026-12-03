package com.magrega.demo.service;

import com.magrega.demo.dto.review.CreateReviewDTO;
import com.magrega.demo.dto.review.ReviewsResponse;
import com.magrega.demo.model.Order;
import com.magrega.demo.model.OrderItem;
import com.magrega.demo.model.Product;
import com.magrega.demo.model.Review;
import com.magrega.demo.model.User;
import com.magrega.demo.model.enums.OrderStatus;
import com.magrega.demo.repository.OrderItemRepo;
import com.magrega.demo.repository.ProductRepo;
import com.magrega.demo.repository.ReviewRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    private static final Integer ORDER_ITEM_ID = 10;
    private static final Integer PRODUCT_ID = 1;

    @Mock private ReviewRepo reviewRepo;
    @Mock private ProductRepo productRepo;
    @Mock private OrderItemRepo orderItemRepo;

    private ReviewService reviewService;

    private User owner;
    private User stranger;
    private Product product;
    private Order order;
    private OrderItem item;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(reviewRepo, productRepo, orderItemRepo);

        owner = new User();
        owner.setId(UUID.fromString("00000000-0000-0000-0000-000000000001"));

        stranger = new User();
        stranger.setId(UUID.fromString("00000000-0000-0000-0000-000000000002"));

        product = new Product();
        product.setId(PRODUCT_ID);
        product.setName("Galaxy S24");

        order = new Order();
        order.setUser(owner);
        order.setOrderStatus(OrderStatus.DELIVERED);

        item = new OrderItem();
        item.setId(ORDER_ITEM_ID);
        item.setOrder(order);
        item.setProduct(product);
    }

    private static void assertStatus(Throwable t, HttpStatus expected) {
        assertThat(t).isInstanceOfSatisfying(ResponseStatusException.class,
                e -> assertThat(e.getStatusCode()).isEqualTo(expected));
    }

    // ─────────────────────────────────────────────
    // getForProduct()
    // ─────────────────────────────────────────────

    @Test
    void getForProduct_ShouldThrow404_WhenProductDoesNotExist() {
        when(productRepo.existsById(99)).thenReturn(false);

        assertThatThrownBy(() -> reviewService.getForProduct(99))
                .satisfies(t -> assertStatus(t, HttpStatus.NOT_FOUND));

        verify(reviewRepo, never()).findByProductIdOrderByCreatedAtDesc(any());
    }

    @Test
    void getForProduct_ShouldRoundAverageToOneDecimal() {
        // deep stubs let us stub getStats().getAverage() without naming the projection type
        ReviewRepo deepRepo = mock(ReviewRepo.class, RETURNS_DEEP_STUBS);
        ReviewService service = new ReviewService(deepRepo, productRepo, orderItemRepo);

        when(productRepo.existsById(PRODUCT_ID)).thenReturn(true);
        when(deepRepo.getStats(PRODUCT_ID).getAverage()).thenReturn(4.26);
        when(deepRepo.getStats(PRODUCT_ID).getTotal()).thenReturn(2L);
        when(deepRepo.findByProductIdOrderByCreatedAtDesc(PRODUCT_ID)).thenReturn(List.of());

        ReviewsResponse result = service.getForProduct(PRODUCT_ID);

        assertThat(result.averageRating()).isEqualTo(4.3);
        assertThat(result.reviewCount()).isEqualTo(2L);
        assertThat(result.reviews()).isEmpty();
    }

    // ─────────────────────────────────────────────
    // create()
    // ─────────────────────────────────────────────

    @Test
    void create_ShouldSaveReviewLinkedToItemProductAndUser() {
        when(orderItemRepo.findById(ORDER_ITEM_ID)).thenReturn(Optional.of(item));
        when(reviewRepo.existsByOrderItemId(ORDER_ITEM_ID)).thenReturn(false);
        when(reviewRepo.saveAndFlush(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        reviewService.create(ORDER_ITEM_ID, owner, new CreateReviewDTO(5, "Excellent phone!", true));

        ArgumentCaptor<Review> captor = ArgumentCaptor.forClass(Review.class);
        verify(reviewRepo).saveAndFlush(captor.capture());
        Review saved = captor.getValue();

        assertThat(saved.getOrderItem()).isSameAs(item);
        assertThat(saved.getProduct()).isSameAs(product);
        assertThat(saved.getUser()).isSameAs(owner);
        assertThat(saved.getRating()).isEqualTo(5);
        assertThat(saved.getComment()).isEqualTo("Excellent phone!");
        assertThat(saved.isAnonymous()).isTrue();
    }

    @Test
    void create_ShouldTrimComment() {
        when(orderItemRepo.findById(ORDER_ITEM_ID)).thenReturn(Optional.of(item));
        when(reviewRepo.saveAndFlush(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        reviewService.create(ORDER_ITEM_ID, owner, new CreateReviewDTO(4, "  Nice  ", false));

        ArgumentCaptor<Review> captor = ArgumentCaptor.forClass(Review.class);
        verify(reviewRepo).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getComment()).isEqualTo("Nice");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void create_ShouldStoreNullComment_WhenCommentIsBlank(String blank) {
        when(orderItemRepo.findById(ORDER_ITEM_ID)).thenReturn(Optional.of(item));
        when(reviewRepo.saveAndFlush(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        reviewService.create(ORDER_ITEM_ID, owner, new CreateReviewDTO(4, blank, false));

        ArgumentCaptor<Review> captor = ArgumentCaptor.forClass(Review.class);
        verify(reviewRepo).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getComment()).isNull();
    }

    @Test
    void create_ShouldThrow404_WhenOrderItemNotFound() {
        when(orderItemRepo.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.create(99, owner, new CreateReviewDTO(5, "x", false)))
                .satisfies(t -> assertStatus(t, HttpStatus.NOT_FOUND));

        verify(reviewRepo, never()).saveAndFlush(any());
    }

    @Test
    void create_ShouldThrow404_WhenItemBelongsToAnotherUser() {
        when(orderItemRepo.findById(ORDER_ITEM_ID)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> reviewService.create(ORDER_ITEM_ID, stranger, new CreateReviewDTO(5, "x", false)))
                .satisfies(t -> assertStatus(t, HttpStatus.NOT_FOUND));

        verify(reviewRepo, never()).saveAndFlush(any());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, mode = EnumSource.Mode.EXCLUDE, names = "DELIVERED")
    void create_ShouldThrow403_WhenOrderNotDelivered(OrderStatus status) {
        order.setOrderStatus(status);
        when(orderItemRepo.findById(ORDER_ITEM_ID)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> reviewService.create(ORDER_ITEM_ID, owner, new CreateReviewDTO(5, "x", false)))
                .satisfies(t -> assertStatus(t, HttpStatus.FORBIDDEN));

        verify(reviewRepo, never()).saveAndFlush(any());
    }

    @Test
    void create_ShouldThrow409_WhenItemAlreadyReviewed() {
        when(orderItemRepo.findById(ORDER_ITEM_ID)).thenReturn(Optional.of(item));
        when(reviewRepo.existsByOrderItemId(ORDER_ITEM_ID)).thenReturn(true);

        assertThatThrownBy(() -> reviewService.create(ORDER_ITEM_ID, owner, new CreateReviewDTO(5, "x", false)))
                .satisfies(t -> assertStatus(t, HttpStatus.CONFLICT));

        verify(reviewRepo, never()).saveAndFlush(any());
    }

    @Test
    void create_ShouldThrow409_WhenUniqueConstraintRaceOccurs() {
        when(orderItemRepo.findById(ORDER_ITEM_ID)).thenReturn(Optional.of(item));
        when(reviewRepo.existsByOrderItemId(ORDER_ITEM_ID)).thenReturn(false);
        when(reviewRepo.saveAndFlush(any(Review.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate order_item_id"));

        assertThatThrownBy(() -> reviewService.create(ORDER_ITEM_ID, owner, new CreateReviewDTO(5, "x", false)))
                .satisfies(t -> assertStatus(t, HttpStatus.CONFLICT));
    }

    // ─────────────────────────────────────────────
    // update()
    // ─────────────────────────────────────────────

    private Review existingReview() {
        Review r = new Review();
        r.setOrderItem(item);
        r.setProduct(product);
        r.setUser(owner);
        r.setRating(2);
        r.setComment("Old comment");
        r.setAnonymous(false);
        return r;
    }

    @Test
    void update_ShouldModifyManagedEntity() {
        Review review = existingReview();
        when(reviewRepo.findByOrderItemId(ORDER_ITEM_ID)).thenReturn(Optional.of(review));

        reviewService.update(ORDER_ITEM_ID, owner, new CreateReviewDTO(5, "  Changed my mind  ", true));

        assertThat(review.getRating()).isEqualTo(5);
        assertThat(review.getComment()).isEqualTo("Changed my mind");
        assertThat(review.isAnonymous()).isTrue();
        // update relies on dirty checking, so no explicit save should happen
        verify(reviewRepo, never()).save(any());
        verify(reviewRepo, never()).saveAndFlush(any());
    }

    @Test
    void update_ShouldClearComment_WhenBlank() {
        Review review = existingReview();
        when(reviewRepo.findByOrderItemId(ORDER_ITEM_ID)).thenReturn(Optional.of(review));

        reviewService.update(ORDER_ITEM_ID, owner, new CreateReviewDTO(3, "   ", false));

        assertThat(review.getComment()).isNull();
    }

    @Test
    void update_ShouldThrow404_WhenReviewNotFound() {
        when(reviewRepo.findByOrderItemId(ORDER_ITEM_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.update(ORDER_ITEM_ID, owner, new CreateReviewDTO(5, "x", false)))
                .satisfies(t -> assertStatus(t, HttpStatus.NOT_FOUND));
    }

    @Test
    void update_ShouldThrow404_WhenReviewBelongsToAnotherUser() {
        Review review = existingReview();
        when(reviewRepo.findByOrderItemId(ORDER_ITEM_ID)).thenReturn(Optional.of(review));

        assertThatThrownBy(() -> reviewService.update(ORDER_ITEM_ID, stranger, new CreateReviewDTO(5, "hacked", false)))
                .satisfies(t -> assertStatus(t, HttpStatus.NOT_FOUND));

        assertThat(review.getRating()).isEqualTo(2);
        assertThat(review.getComment()).isEqualTo("Old comment");
    }
}