package com.glowmodest.partnerstore.repository;

import com.glowmodest.partnerstore.model.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, String> {
    Optional<CustomerOrder> findByIdAndUserId(String id, String userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.id = :id and o.userId = :userId")
    Optional<CustomerOrder> findByIdAndUserIdForUpdate(@Param("id") String id, @Param("userId") String userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.id = :id")
    Optional<CustomerOrder> findByIdForAdminUpdate(@Param("id") String id);
    Optional<CustomerOrder> findByPaymentRef(String paymentRef);
}
