package com.glowmodest.favorites;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface FeedbackRepository extends JpaRepository<Feedback,Long> {
 List<Feedback> findByProductId(Long productId); List<Feedback> findByUserId(Long userId);
}
