package com.yubi.bondforge.persistence.repository;

import com.yubi.bondforge.persistence.entity.YieldRecordEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface YieldRecordRepository extends JpaRepository<YieldRecordEntity, Long> {

    Page<YieldRecordEntity> findByIsin(String isin, Pageable pageable);
}
