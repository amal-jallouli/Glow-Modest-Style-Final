package com.glowmodest.favorites;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.assertj.core.api.Assertions.assertThat;
@SpringBootTest(properties="GLOW_JWT_SECRET=favorites-test-only-secret-32-characters") class FavoritesFeedbackServiceTests {
 @Autowired FavoritesFeedbackService service;
 @Test void canAddAndListFavorite(){Favorite f=new Favorite();f.setUserId(9001L);f.setProductId(8001L);service.addFavorite(f);assertThat(service.favoritesByUser(9001L)).anyMatch(x->x.getProductId().equals(8001L));}
 @Test void canAddAndListFeedback(){Feedback f=new Feedback();f.setUserId(9002L);f.setProductId(8002L);f.setRating(5);f.setComment("Excellent");service.addFeedback(f);assertThat(service.feedbackByProduct(8002L)).anyMatch(x->x.getRating()==5);}
}
