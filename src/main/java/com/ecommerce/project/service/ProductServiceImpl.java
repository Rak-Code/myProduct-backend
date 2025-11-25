package com.ecommerce.project.service;

import com.ecommerce.project.dto.ProductRequestDTO;
import com.ecommerce.project.dto.ProductResponseDTO;
import com.ecommerce.project.entity.Product;
import com.ecommerce.project.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ImageStorageService imageStorageService;

    @Override
    public ProductResponseDTO createProduct(ProductRequestDTO dto) {

        Product product = new Product();
        product.setName(dto.name());
        product.setDescription(dto.description());
        product.setCategoryId(dto.categoryId());
        product.setPrice(dto.price());
        product.setStockQuantity(dto.stockQuantity());
        product.setImageUrls(dto.imageUrls());
        product.setSize(dto.size());
        product.setColor(dto.color());

        Product saved = productRepository.save(product);

        return toDTO(saved);
    }

    @Override
    public ProductResponseDTO createProductWithImages(ProductRequestDTO dto, MultipartFile[] images) {
        List<String> imageUrls = new ArrayList<>();
        
        // Upload images if provided
        if (images != null && images.length > 0) {
            try {
                List<MultipartFile> imageList = Arrays.asList(images);
                imageUrls = imageStorageService.uploadImages(imageList, "products");
                log.info("Uploaded {} images for new product", imageUrls.size());
            } catch (Exception e) {
                log.error("Failed to upload images: {}", e.getMessage());
                throw new RuntimeException("Failed to upload product images: " + e.getMessage());
            }
        }
        
        // Create product with uploaded image URLs
        Product product = new Product();
        product.setName(dto.name());
        product.setDescription(dto.description());
        product.setCategoryId(dto.categoryId());
        product.setPrice(dto.price());
        product.setStockQuantity(dto.stockQuantity());
        product.setImageUrls(imageUrls);
        product.setSize(dto.size());
        product.setColor(dto.color());

        Product saved = productRepository.save(product);
        log.info("Created product with ID: {} and {} images", saved.getId(), imageUrls.size());

        return toDTO(saved);
    }

    @Override
    public ProductResponseDTO updateProduct(String id, ProductRequestDTO dto) {

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        product.setName(dto.name());
        product.setDescription(dto.description());
        product.setCategoryId(dto.categoryId());
        product.setPrice(dto.price());
        product.setStockQuantity(dto.stockQuantity());
        product.setImageUrls(dto.imageUrls());
        product.setSize(dto.size());
        product.setColor(dto.color());

        return toDTO(productRepository.save(product));
    }

    @Override
    public ProductResponseDTO updateProductWithImages(String id, ProductRequestDTO dto, MultipartFile[] images, boolean keepExistingImages) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        List<String> imageUrls = new ArrayList<>();
        
        // Keep existing images if requested
        if (keepExistingImages && product.getImageUrls() != null) {
            imageUrls.addAll(product.getImageUrls());
        } else if (!keepExistingImages && product.getImageUrls() != null) {
            // Delete old images from R2
            try {
                imageStorageService.deleteImages(product.getImageUrls());
                log.info("Deleted {} old images for product {}", product.getImageUrls().size(), id);
            } catch (Exception e) {
                log.warn("Failed to delete old images: {}", e.getMessage());
            }
        }
        
        // Upload new images if provided
        if (images != null && images.length > 0) {
            try {
                List<MultipartFile> imageList = Arrays.asList(images);
                List<String> newImageUrls = imageStorageService.uploadImages(imageList, "products");
                imageUrls.addAll(newImageUrls);
                log.info("Uploaded {} new images for product {}", newImageUrls.size(), id);
            } catch (Exception e) {
                log.error("Failed to upload new images: {}", e.getMessage());
                throw new RuntimeException("Failed to upload product images: " + e.getMessage());
            }
        }

        product.setName(dto.name());
        product.setDescription(dto.description());
        product.setCategoryId(dto.categoryId());
        product.setPrice(dto.price());
        product.setStockQuantity(dto.stockQuantity());
        product.setImageUrls(imageUrls);
        product.setSize(dto.size());
        product.setColor(dto.color());

        Product updated = productRepository.save(product);
        log.info("Updated product {} with {} total images", id, imageUrls.size());

        return toDTO(updated);
    }

    @Override
    public void deleteProduct(String id) {
        // Get product to delete its images
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found"));
        
        // Delete images from R2 storage
        if (product.getImageUrls() != null && !product.getImageUrls().isEmpty()) {
            try {
                imageStorageService.deleteImages(product.getImageUrls());
                log.info("Deleted {} images for product {}", product.getImageUrls().size(), id);
            } catch (Exception e) {
                log.warn("Failed to delete images for product {}: {}", id, e.getMessage());
            }
        }
        
        productRepository.deleteById(id);
        log.info("Deleted product {}", id);
    }

    @Override
    public List<ProductResponseDTO> getProductsByCategory(String categoryId) {
        return productRepository.findByCategoryId(categoryId)
                .stream().map(this::toDTO).collect(java.util.stream.Collectors.toList());
    }

    @Override
    public List<ProductResponseDTO> searchProducts(String keyword) {
        return productRepository.findByNameContainingIgnoreCase(keyword)
                .stream().map(this::toDTO).collect(java.util.stream.Collectors.toList());
    }

    @Override
    public ProductResponseDTO getProduct(String id) {
        return productRepository.findById(id)
                .map(this::toDTO)
                .orElseThrow(() -> new RuntimeException("Product not found"));
    }

    @Override
    public List<ProductResponseDTO> getAllProducts() {
        return productRepository.findAll()
                .stream()
                .map(this::toDTO)
                .collect(java.util.stream.Collectors.toList());
    }

    private ProductResponseDTO toDTO(Product p) {
        return new ProductResponseDTO(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getPrice(),
                p.getStockQuantity(),
                p.getCategoryId(),
                p.getColor(),
                p.getSize(),
                p.getImageUrls()
        );
    }
}
