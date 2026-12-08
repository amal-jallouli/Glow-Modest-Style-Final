package com.glowmodest.partnerstore.model;
import jakarta.persistence.*;
@Entity
@Table(name="redeemed_basket_coupons")
public class RedeemedBasketCoupon {
 @Id @Column(name="coupon_code",length=40) private String couponCode;
 @Column(name="user_id",length=80,nullable=false) private String userId;
 @Column(name="order_id",length=36,nullable=false) private String orderId;
 protected RedeemedBasketCoupon() {}
}
