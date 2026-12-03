package com.magrega.demo.service;

import com.magrega.demo.dto.product.ProductDTO;
import com.magrega.demo.model.Category;
import com.magrega.demo.model.Product;
import com.magrega.demo.repository.CategoryRepo;
import com.magrega.demo.repository.ProductRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepo productRepo;

    @Mock
    private CategoryRepo categoryRepo;

    @InjectMocks
    private ProductService productService;

    private Product mockProduct;
    private Category mockCategory;
    private ProductDTO mockProductDTO;

    @BeforeEach
    void setUp() {
        mockCategory = new Category();
        mockCategory.setId(1);
        mockCategory.setName("Electronics");

        mockProduct = new Product();
        mockProduct.setId(1);
        mockProduct.setBrand("Samsung");
        mockProduct.setName("Galaxy S24");
        mockProduct.setDescription("Flagship smartphone");
        mockProduct.setPrice(new BigDecimal("999.99"));
        mockProduct.setReleaseDate(new Date(0));
        mockProduct.setIsAvailable(true);
        mockProduct.setQuantity(50);
        mockProduct.setCategories(new HashSet<>(Set.of(mockCategory)));

        mockProductDTO = new ProductDTO();
        mockProductDTO.setBrand("Samsung");
        mockProductDTO.setName("Galaxy S24");
        mockProductDTO.setDescription("Flagship smartphone");
        mockProductDTO.setPrice(new BigDecimal("999.99"));
        mockProductDTO.setReleaseDate(new Date(0));
        mockProductDTO.setIsAvailable(true);
        mockProductDTO.setQuantity(50);
        mockProductDTO.setImageUrl("http://img/s24.png");
        mockProductDTO.setCompareAtPrice(new BigDecimal("1199.99"));
        mockProductDTO.setCategoryIds(Set.of(1));
    }

    // ─────────────────────────────────────────────
    // getProducts()
    // ─────────────────────────────────────────────

    @Test
    void getProducts_ShouldReturnAllProducts() {
        when(productRepo.findAll()).thenReturn(List.of(mockProduct));

        List<Product> result = productService.getProducts();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Galaxy S24");
        verify(productRepo, times(1)).findAll();
    }

    @Test
    void getProducts_ShouldReturnEmptyList_WhenNoProducts() {
        when(productRepo.findAll()).thenReturn(List.of());

        assertThat(productService.getProducts()).isEmpty();
        verify(productRepo, times(1)).findAll();
    }

    // ─────────────────────────────────────────────
    // getProductById()
    // ─────────────────────────────────────────────

    @Test
    void getProductById_ShouldReturnProduct_WhenExists() {
        when(productRepo.findById(1)).thenReturn(Optional.of(mockProduct));

        Product result = productService.getProductById(1);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1);
        assertThat(result.getBrand()).isEqualTo("Samsung");
    }

    @Test
    void getProductById_ShouldReturnNull_WhenNotFound() {
        when(productRepo.findById(99)).thenReturn(Optional.empty());

        assertThat(productService.getProductById(99)).isNull();
    }

    // ─────────────────────────────────────────────
    // addProduct() / addProductAndReturn()
    // ─────────────────────────────────────────────

    @Test
    void addProduct_ShouldSaveProductWithDtoFieldsAndResolvedCategories() {
        when(categoryRepo.findAllById(Set.of(1))).thenReturn(List.of(mockCategory));

        productService.addProduct(mockProductDTO);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepo, times(1)).save(captor.capture());
        Product saved = captor.getValue();

        assertThat(saved.getBrand()).isEqualTo("Samsung");
        assertThat(saved.getName()).isEqualTo("Galaxy S24");
        assertThat(saved.getDescription()).isEqualTo("Flagship smartphone");
        assertThat(saved.getPrice()).isEqualByComparingTo("999.99");
        assertThat(saved.getCompareAtPrice()).isEqualByComparingTo("1199.99");
        assertThat(saved.getImageUrl()).isEqualTo("http://img/s24.png");
        assertThat(saved.getIsAvailable()).isTrue();
        assertThat(saved.getQuantity()).isEqualTo(50);
        assertThat(saved.getCategories()).containsExactly(mockCategory);
    }

    @Test
    void addProduct_ShouldSaveWithNoCategories_WhenCategoryIdsNull() {
        mockProductDTO.setCategoryIds(null);

        productService.addProduct(mockProductDTO);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepo).save(captor.capture());
        assertThat(captor.getValue().getCategories()).isEmpty();
        verifyNoInteractions(categoryRepo);
    }

    @Test
    void addProduct_ShouldSaveWithNoCategories_WhenCategoryIdsEmpty() {
        mockProductDTO.setCategoryIds(Set.of());

        productService.addProduct(mockProductDTO);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepo).save(captor.capture());
        assertThat(captor.getValue().getCategories()).isEmpty();
        verifyNoInteractions(categoryRepo);
    }

    @Test
    void addProduct_ShouldThrow_WhenAnyCategoryNotFound() {
        mockProductDTO.setCategoryIds(Set.of(1, 99));
        // repo only finds one of the two requested ids
        when(categoryRepo.findAllById(Set.of(1, 99))).thenReturn(List.of(mockCategory));

        assertThatThrownBy(() -> productService.addProduct(mockProductDTO))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("One or more categories not found");

        verify(productRepo, never()).save(any());
    }

    @Test
    void addProductAndReturn_ShouldReturnSavedProduct() {
        when(categoryRepo.findAllById(Set.of(1))).thenReturn(List.of(mockCategory));
        when(productRepo.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product result = productService.addProductAndReturn(mockProductDTO);

        assertThat(result.getName()).isEqualTo("Galaxy S24");
        assertThat(result.getCategories()).containsExactly(mockCategory);
    }

    // ─────────────────────────────────────────────
    // updateProduct()
    // ─────────────────────────────────────────────

    @Test
    void updateProduct_ShouldCallSave_WithGivenProduct() {
        productService.updateProduct(mockProduct);

        verify(productRepo, times(1)).save(mockProduct);
    }

    // ─────────────────────────────────────────────
    // updateProductById()
    // ─────────────────────────────────────────────

    @Test
    void updateProductById_ShouldApplyAllProvidedFields() {
        Category other = new Category();
        other.setId(2);
        other.setName("Phones");

        ProductDTO dto = new ProductDTO();
        dto.setBrand("Apple");
        dto.setName("iPhone 16");
        dto.setDescription("New");
        dto.setPrice(new BigDecimal("799.99"));
        dto.setIsAvailable(false);
        dto.setQuantity(30);
        dto.setImageUrl("http://img/iphone.png");
        dto.setCompareAtPrice(new BigDecimal("899.99"));
        dto.setCategoryIds(Set.of(2));

        when(productRepo.findById(1)).thenReturn(Optional.of(mockProduct));
        when(categoryRepo.findAllById(Set.of(2))).thenReturn(List.of(other));
        when(productRepo.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product result = productService.updateProductById(1, dto);

        assertThat(result.getBrand()).isEqualTo("Apple");
        assertThat(result.getName()).isEqualTo("iPhone 16");
        assertThat(result.getDescription()).isEqualTo("New");
        assertThat(result.getPrice()).isEqualByComparingTo("799.99");
        assertThat(result.getIsAvailable()).isFalse();
        assertThat(result.getQuantity()).isEqualTo(30);
        assertThat(result.getImageUrl()).isEqualTo("http://img/iphone.png");
        assertThat(result.getCompareAtPrice()).isEqualByComparingTo("899.99");
        assertThat(result.getCategories()).containsExactly(other);
    }

    @Test
    void updateProductById_ShouldLeaveFieldsUntouched_WhenDtoFieldsAreNull() {
        ProductDTO dto = new ProductDTO();
        // the DTO defaults isAvailable=false and quantity=0, so null them to mean "not provided"
        dto.setIsAvailable(null);
        dto.setQuantity(null);
        dto.setPrice(new BigDecimal("799.99"));

        when(productRepo.findById(1)).thenReturn(Optional.of(mockProduct));
        when(productRepo.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product result = productService.updateProductById(1, dto);

        assertThat(result.getPrice()).isEqualByComparingTo("799.99");
        assertThat(result.getBrand()).isEqualTo("Samsung");
        assertThat(result.getName()).isEqualTo("Galaxy S24");
        assertThat(result.getIsAvailable()).isTrue();
        assertThat(result.getQuantity()).isEqualTo(50);
        assertThat(result.getCategories()).containsExactly(mockCategory);
        verifyNoInteractions(categoryRepo);
    }

    @Test
    void updateProductById_ShouldThrow_WhenProductNotFound() {
        when(productRepo.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProductById(99, new ProductDTO()))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Product not found");

        verify(productRepo, never()).save(any());
    }

    @Test
    void updateProductById_ShouldThrow_WhenCategoryNotFound() {
        ProductDTO dto = new ProductDTO();
        dto.setCategoryIds(Set.of(99));

        when(productRepo.findById(1)).thenReturn(Optional.of(mockProduct));
        when(categoryRepo.findAllById(Set.of(99))).thenReturn(List.of());

        assertThatThrownBy(() -> productService.updateProductById(1, dto))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("One or more categories not found");

        verify(productRepo, never()).save(any());
    }

    // ─────────────────────────────────────────────
    // updateStock()
    // ─────────────────────────────────────────────

    @Test
    void updateStock_ShouldSetQuantityAndSave() {
        when(productRepo.findById(1)).thenReturn(Optional.of(mockProduct));
        when(productRepo.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product result = productService.updateStock(1, 7);

        assertThat(result.getQuantity()).isEqualTo(7);
        verify(productRepo).save(mockProduct);
    }

    @Test
    void updateStock_ShouldThrow_WhenProductNotFound() {
        when(productRepo.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateStock(99, 7))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Product not found");

        verify(productRepo, never()).save(any());
    }

    // ─────────────────────────────────────────────
    // searchProducts()
    // ─────────────────────────────────────────────

    @Test
    void searchProducts_ShouldPassThroughNonBlankFilters() {
        BigDecimal min = new BigDecimal("100");
        BigDecimal max = new BigDecimal("1000");
        when(productRepo.search("galaxy", "phones", min, max)).thenReturn(List.of(mockProduct));

        List<Product> result = productService.searchProducts("galaxy", "phones", min, max);

        assertThat(result).containsExactly(mockProduct);
    }

    @Test
    void searchProducts_ShouldConvertBlankOrNullSearchAndCategoryToNull() {
        BigDecimal min = new BigDecimal("100");
        BigDecimal max = new BigDecimal("1000");
        when(productRepo.search(isNull(), isNull(), eq(min), eq(max))).thenReturn(List.of());

        productService.searchProducts("   ", null, min, max);

        verify(productRepo).search(isNull(), isNull(), eq(min), eq(max));
    }

    // ─────────────────────────────────────────────
    // deleteProductById()
    // ─────────────────────────────────────────────

    @Test
    void deleteProductById_ShouldCallDeleteById_WithCorrectId() {
        productService.deleteProductById(1);

        verify(productRepo, times(1)).deleteById(1);
        verifyNoInteractions(categoryRepo);
    }
}