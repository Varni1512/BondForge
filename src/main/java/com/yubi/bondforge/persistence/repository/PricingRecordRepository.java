package com.yubi.bondforge.persistence.repository;

import com.yubi.bondforge.persistence.entity.PricingRecordEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PricingRecordRepository extends JpaRepository<PricingRecordEntity, Long> {

    Page<PricingRecordEntity> findByIsin(String isin, Pageable pageable);
}
