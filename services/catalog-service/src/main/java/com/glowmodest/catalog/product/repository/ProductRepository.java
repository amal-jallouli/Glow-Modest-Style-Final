
package com.glowmodest.catalog.product.repository;

import com.glowmodest.catalog.product.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Query("""
        select p from Product p
        where (
            cast(:q as String) is null
            or lower(p.name) like lower(concat('%', cast(:q as String), '%'))
            or lower(coalesce(p.description, '')) like lower(concat('%', cast(:q as String), '%'))
        )
        and (
            cast(:category as String) is null
            or lower(p.category) = lower(cast(:category as String))
        )
        and (
            cast(:brand as String) is null
            or lower(coalesce(p.brand, '')) = lower(cast(:brand as String))
        )
        and (
            :minPrice is null
            or p.price >= :minPrice
        )
        and (
            :maxPrice is null
            or p.price <= :maxPrice
        )
        and (
            cast(:partnerSlug as String) is null
            or p.partnerSlug = cast(:partnerSlug as String)
        )
        """)
    Page<Product> search(
            @Param("q") String q,
            @Param("category") String category,
            @Param("brand") String brand,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("partnerSlug") String partnerSlug,
            Pageable pageable
    );
}
