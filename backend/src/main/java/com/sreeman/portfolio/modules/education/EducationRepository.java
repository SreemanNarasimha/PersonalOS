package com.sreeman.portfolio.modules.education;

import com.sreeman.portfolio.common.entity.ContentStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EducationRepository extends JpaRepository<Education, Long> {

	List<Education> findByStatusOrderByDisplayOrderAscStartYearDesc(ContentStatus status);

	List<Education> findAllByOrderByDisplayOrderAscStartYearDesc();
}
