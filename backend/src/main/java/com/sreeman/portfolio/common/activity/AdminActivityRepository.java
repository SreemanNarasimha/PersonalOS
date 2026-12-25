package com.sreeman.portfolio.common.activity;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminActivityRepository extends JpaRepository<AdminActivity, Long> {

	Page<AdminActivity> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);

	List<AdminActivity> findTop10ByOrderByCreatedAtDescIdDesc();
}
