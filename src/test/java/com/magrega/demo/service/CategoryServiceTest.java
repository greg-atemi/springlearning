package com.magrega.demo.service;

import com.magrega.demo.dto.category.CategoryDTO;
import com.magrega.demo.model.Category;
import com.magrega.demo.repository.CategoryRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepo categoryRepo;

    @InjectMocks
    private CategoryService categoryService;

    private Category mockCategory;

    @BeforeEach
    void setUp() {
        mockCategory = new Category();
        mockCategory.setId(1);
        mockCategory.setName("Electronics");
        mockCategory.setImageUrl("http://img/electronics.png");
    }

    private static void assertStatus(Throwable t, HttpStatus expected) {
        assertThat(t).isInstanceOfSatisfying(ResponseStatusException.class,
                e -> assertThat(e.getStatusCode()).isEqualTo(expected));
    }

    // ─────────────────────────────────────────────
    // getCategories()
    // ─────────────────────────────────────────────

    @Test
    void getCategories_ShouldReturnAllCategories() {
        when(categoryRepo.findAll()).thenReturn(List.of(mockCategory));

        List<Category> result = categoryService.getCategories();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Electronics");
        verify(categoryRepo, times(1)).findAll();
    }

    @Test
    void getCategories_ShouldReturnEmptyList_WhenNoCategories() {
        when(categoryRepo.findAll()).thenReturn(List.of());

        List<Category> result = categoryService.getCategories();

        assertThat(result).isEmpty();
        verify(categoryRepo, times(1)).findAll();
    }

    // ─────────────────────────────────────────────
    // getCategoryById()
    // ─────────────────────────────────────────────

    @Test
    void getCategoryById_ShouldReturnCategory_WhenExists() {
        when(categoryRepo.findById(1)).thenReturn(Optional.of(mockCategory));

        Category result = categoryService.getCategoryById(1);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1);
        assertThat(result.getName()).isEqualTo("Electronics");
        verify(categoryRepo, times(1)).findById(1);
    }

    @Test
    void getCategoryById_ShouldReturnNull_WhenNotFound() {
        when(categoryRepo.findById(99)).thenReturn(Optional.empty());

        Category result = categoryService.getCategoryById(99);

        assertThat(result).isNull();
        verify(categoryRepo, times(1)).findById(99);
    }

    // ─────────────────────────────────────────────
    // createCategory()
    // ─────────────────────────────────────────────

    @Test
    void createCategory_ShouldSaveNewCategory_WithFieldsFromDto() {
        when(categoryRepo.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category result = categoryService.createCategory(
                new CategoryDTO("Home & Kitchen", "http://img/home.png"));

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepo, times(1)).save(captor.capture());

        Category saved = captor.getValue();
        assertThat(saved.getId()).isNull();
        assertThat(saved.getName()).isEqualTo("Home & Kitchen");
        assertThat(saved.getImageUrl()).isEqualTo("http://img/home.png");
        assertThat(result).isSameAs(saved);
    }

    @Test
    void createCategory_ShouldAllowNullImageUrl() {
        when(categoryRepo.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category result = categoryService.createCategory(new CategoryDTO("Books", null));

        assertThat(result.getName()).isEqualTo("Books");
        assertThat(result.getImageUrl()).isNull();
    }

    // ─────────────────────────────────────────────
    // updateCategory()
    // ─────────────────────────────────────────────

    @Test
    void updateCategory_ShouldApplyDtoFieldsAndSave_WhenExists() {
        when(categoryRepo.findById(1)).thenReturn(Optional.of(mockCategory));
        when(categoryRepo.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category result = categoryService.updateCategory(
                1, new CategoryDTO("Home & Kitchen", "http://img/home.png"));

        assertThat(result.getId()).isEqualTo(1);
        assertThat(result.getName()).isEqualTo("Home & Kitchen");
        assertThat(result.getImageUrl()).isEqualTo("http://img/home.png");
        verify(categoryRepo, times(1)).save(mockCategory);
    }

    @Test
    void updateCategory_ShouldThrow404_WhenNotFound() {
        when(categoryRepo.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.updateCategory(99, new CategoryDTO("X", null)))
                .satisfies(t -> assertStatus(t, HttpStatus.NOT_FOUND));

        verify(categoryRepo, never()).save(any());
    }

    // ─────────────────────────────────────────────
    // deleteCategory()
    // ─────────────────────────────────────────────

    @Test
    void deleteCategory_ShouldDeleteById_WhenExists() {
        when(categoryRepo.existsById(1)).thenReturn(true);

        categoryService.deleteCategory(1);

        verify(categoryRepo, times(1)).deleteById(1);
    }

    @Test
    void deleteCategory_ShouldThrow404_WhenNotFound() {
        when(categoryRepo.existsById(99)).thenReturn(false);

        assertThatThrownBy(() -> categoryService.deleteCategory(99))
                .satisfies(t -> assertStatus(t, HttpStatus.NOT_FOUND));

        verify(categoryRepo, never()).deleteById(any());
    }

    @Test
    void deleteCategory_ShouldThrow409_WhenCategoryStillAssignedToProducts() {
        when(categoryRepo.existsById(1)).thenReturn(true);
        doThrow(new DataIntegrityViolationException("fk violation"))
                .when(categoryRepo).deleteById(1);

        assertThatThrownBy(() -> categoryService.deleteCategory(1))
                .satisfies(t -> assertStatus(t, HttpStatus.CONFLICT));
    }
}