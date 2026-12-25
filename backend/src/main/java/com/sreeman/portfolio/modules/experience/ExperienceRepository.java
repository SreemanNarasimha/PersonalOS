package com.sreeman.portfolio.modules.experience;

import com.sreeman.portfolio.common.entity.ContentStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ExperienceRepository extends JpaRepository<Experience, Long> {

	/** Current roles first, then most recent start date. */
	@Query("""
			select e from Experience e
			where e.status = com.sreeman.portfolio.common.entity.ContentStatus.PUBLISHED
			order by case when e.endDate is null then 0 else 1 end, e.startDate desc, e.displayOrder""")
	List<Experience> findPublished();

	List<Experience> findAllByOrderByDisplayOrderAscStartDateDesc();

	List<Experience> findByStatusOrderByDisplayOrderAscStartDateDesc(ContentStatus status);
}
