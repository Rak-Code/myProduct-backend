package com.ecommerce.project.service;

import com.ecommerce.project.dto.ReviewRequestDTO;
import com.ecommerce.project.entity.Review;
import com.ecommerce.project.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;

    @Override
    @Caching(evict = {
        @CacheEvict(value = "productReviews", key = "#dto.productId()"),
        @CacheEvict(value = "userReviews", key = "#dto.userId()")
    })
    public Review addReview(ReviewRequestDTO dto) {

        if (dto.rating() < 1 || dto.rating() > 5) {
            throw new RuntimeException("Rating must be between 1 and 5");
        }

        Review review = new Review();
        review.setProductId(dto.productId());
        review.setUserId(dto.userId());
        review.setRating(dto.rating());
        review.setComment(dto.comment());

        Review saved = reviewRepository.save(review);
        log.info("Added review for product {} by user {} - Cache invalidated", dto.productId(), dto.userId());
        
        return saved;
    }

    @Override
    public Review getReview(String reviewId) {
        log.info("Fetching review with ID: {}", reviewId);
        return reviewRepository.findById(reviewId)
                .orElseThrow(() -> new RuntimeException("Review not found"));
    }

    @Override
    @Cacheable(value = "productReviews", key = "#productId")
    public List<Review> getProductReviews(String productId) {
        log.info("Fetching reviews for product: {} from database", productId);
        return reviewRepository.findByProductId(productId);
    }

    @Override
    @Cacheable(value = "userReviews", key = "#userId")
    public List<Review> getUserReviews(String userId) {
        log.info("Fetching reviews by user: {} from database", userId);
        return reviewRepository.findByUserId(userId);
    }

    @Override
    public Review updateReview(String reviewId, int rating, String comment) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new RuntimeException("Review not found"));

        review.setRating(rating);
        review.setComment(comment);

        Review updated = reviewRepository.save(review);
        
        // Manually evict caches after update
        evictReviewCaches(updated.getProductId(), updated.getUserId());
        log.info("Updated review {} - Caches invalidated for product {} and user {}", reviewId, updated.getProductId(), updated.getUserId());
        
        return updated;
    }

    @Override
    public void deleteReview(String reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new RuntimeException("Review not found"));
        
        String productId = review.getProductId();
        String userId = review.getUserId();
        
        reviewRepository.deleteById(reviewId);
        
        // Manually evict caches after deletion
        evictReviewCaches(productId, userId);
        log.info("Deleted review {} - Caches invalidated for product {} and user {}", reviewId, productId, userId);
    }
    
    @CacheEvict(value = "productReviews", key = "#productId")
    private void evictProductReviewsCache(String productId) {
        // This method is used to evict product reviews cache
    }
    
    @CacheEvict(value = "userReviews", key = "#userId")
    private void evictUserReviewsCache(String userId) {
        // This method is used to evict user reviews cache
    }
    
    private void evictReviewCaches(String productId, String userId) {
        evictProductReviewsCache(productId);
        evictUserReviewsCache(userId);
    }
}
