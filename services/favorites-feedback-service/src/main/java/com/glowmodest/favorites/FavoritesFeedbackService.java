package com.glowmodest.favorites;
import org.springframework.stereotype.Service;
import java.util.*;
@Service
public class FavoritesFeedbackService {
 private final FavoriteRepository favorites; private final FeedbackRepository feedbacks;
 public FavoritesFeedbackService(FavoriteRepository f,FeedbackRepository r){favorites=f;feedbacks=r;}
 public List<Favorite> favoritesByUser(Long user){return favorites.findByUserId(user);}
 public Favorite addFavorite(Favorite f){if(favorites.existsByUserIdAndProductId(f.getUserId(),f.getProductId())) throw new IllegalArgumentException("Product is already in this user's favorites"); return favorites.save(f);}
 public void removeFavorite(Long user,Long product){if(!favorites.existsByUserIdAndProductId(user,product)) throw new NoSuchElementException("Favorite not found"); favorites.deleteByUserIdAndProductId(user,product);}
 public List<Feedback> feedbackByProduct(Long product){return feedbacks.findByProductId(product);}
 public List<Feedback> feedbackByUser(Long user){return feedbacks.findByUserId(user);}
 public Feedback addFeedback(Feedback f){return feedbacks.save(f);}
 public Feedback updateFeedback(Long id,Feedback f){Feedback old=feedbacks.findById(id).orElseThrow(()->new NoSuchElementException("Feedback "+id+" not found")); old.setRating(f.getRating());old.setComment(f.getComment());return feedbacks.save(old);}
 public Long feedbackOwner(Long id){return feedbacks.findById(id).orElseThrow(()->new NoSuchElementException("Feedback not found")).getUserId();}
 public void deleteFeedback(Long id){if(!feedbacks.existsById(id)) throw new NoSuchElementException("Feedback "+id+" not found");feedbacks.deleteById(id);}
}
