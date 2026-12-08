package com.glowmodest.favorites;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
@Entity @Table(name="favorites", uniqueConstraints=@UniqueConstraint(columnNames={"userId","productId"}))
public class Favorite {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @NotNull private Long userId; @NotNull private Long productId; private LocalDateTime createdAt;
 @PrePersist void onCreate(){createdAt=LocalDateTime.now();}
 public Favorite(){} public Long getId(){return id;} public Long getUserId(){return userId;} public void setUserId(Long v){userId=v;}
 public Long getProductId(){return productId;} public void setProductId(Long v){productId=v;} public LocalDateTime getCreatedAt(){return createdAt;}
}
