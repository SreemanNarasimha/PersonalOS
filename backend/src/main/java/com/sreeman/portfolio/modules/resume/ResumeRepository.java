package com.sreeman.portfolio.modules.resume;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

	List<Resume> findAllByOrderByCreatedAtDesc();

	Optional<Resume> findByActiveTrue();

	boolean existsByActiveTrue();
}