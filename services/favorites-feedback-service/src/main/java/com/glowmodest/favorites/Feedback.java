package com.glowmodest.favorites;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
@Entity @Table(name="feedback")
public class Feedback {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @NotNull private Long userId; @NotNull private Long productId; @NotNull @Min(1) @Max(5) private Integer rating;
 @Size(max=1000) private String comment; private LocalDateTime createdAt;
 @PrePersist void onCreate(){createdAt=LocalDateTime.now();}
 public Feedback(){} public Long getId(){return id;} public Long getUserId(){return userId;} public void setUserId(Long v){userId=v;}
 public Long getProductId(){return productId;} public void setProductId(Long v){productId=v;}
 public Integer getRating(){return rating;} public void setRating(Integer v){rating=v;}
 public String getComment(){return comment;} public void setComment(String v){comment=v;} public LocalDateTime getCreatedAt(){return createdAt;}
}
