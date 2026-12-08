package com.glowmodest.catalog.look.repository;

import com.glowmodest.catalog.look.entity.Look;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LookRepository extends JpaRepository<Look, Long> {

    @Query("""
            select distinct l from Look l
            where (cast(:q as String) is null
                   or lower(l.title) like lower(concat('%', cast(:q as String), '%'))
                   or lower(coalesce(l.description, '')) like lower(concat('%', cast(:q as String), '%')))
              and (cast(:occasion as String) is null
                   or lower(coalesce(l.occasion, '')) = lower(cast(:occasion as String)))
            """)
    Page<Look> search(@Param("q") String q,
                      @Param("occasion") String occasion,
                      Pageable pageable);
}
