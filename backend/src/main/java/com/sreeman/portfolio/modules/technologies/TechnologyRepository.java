package com.sreeman.portfolio.modules.technologies;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TechnologyRepository extends JpaRepository<Technology, Long> {

	Optional<Technology> findByNameIgnoreCase(String name);

	boolean existsBySlug(String slug);

	@Query("""
			select distinct t from Project p join p.technologies t
			where p.status = com.sreeman.portfolio.common.entity.ContentStatus.PUBLISHED
			order by t.name""")
	List<Technology> findUsedByPublishedProjects();
}
