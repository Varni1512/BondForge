package com.yubi.bondforge.persistence.repository;

import com.yubi.bondforge.persistence.entity.RiskRecordEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RiskRecordRepository extends JpaRepository<RiskRecordEntity, Long> {

    Page<RiskRecordEntity> findByIsin(String isin, Pageable pageable);
}
