package com.ecommerce.project.service;

import com.ecommerce.project.entity.Category;
import com.ecommerce.project.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    @Override
    @CacheEvict(value = "allCategories", allEntries = true)
    public Category createCategory(String name) {

        Category category = new Category();
        category.setName(name);

        Category saved = categoryRepository.save(category);
        log.info("Created category with ID: {} - Cache invalidated for allCategories", saved.getId());
        
        return saved;
    }

    @Override
    @Cacheable(value = "categories", key = "#categoryId")
    public Category getCategory(String categoryId) {
        log.info("Fetching category with ID: {} from database", categoryId);
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new RuntimeException("Category not found"));
    }

    @Override
    @Cacheable(value = "allCategories")
    public List<Category> getAllCategories() {
        log.info("Fetching all categories from database");
        return categoryRepository.findAll();
    }

    @Override
    @Caching(
        put = @CachePut(value = "categories", key = "#categoryId"),
        evict = @CacheEvict(value = "allCategories", allEntries = true)
    )
    public Category updateCategory(String categoryId, String name) {

        Category category = getCategory(categoryId);
        category.setName(name);

        Category updated = categoryRepository.save(category);
        log.info("Updated category {} - Cache updated", categoryId);
        
        return updated;
    }

    @Override
    @Caching(evict = {
        @CacheEvict(value = "categories", key = "#categoryId"),
        @CacheEvict(value = "allCategories", allEntries = true),
        @CacheEvict(value = "productsByCategory", key = "#categoryId")
    })
    public void deleteCategory(String categoryId) {
        categoryRepository.deleteById(categoryId);
        log.info("Deleted category {} - All related caches invalidated", categoryId);
    }
}
