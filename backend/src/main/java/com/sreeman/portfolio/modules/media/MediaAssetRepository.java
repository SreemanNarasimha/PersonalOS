package com.sreeman.portfolio.modules.media;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, Long> {

	Page<MediaAsset> findByPurpose(String purpose, Pageable pageable);
}