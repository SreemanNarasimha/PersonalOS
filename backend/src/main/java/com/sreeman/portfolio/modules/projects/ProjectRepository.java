package com.sreeman.portfolio.modules.projects;

import com.sreeman.portfolio.common.entity.ContentStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProjectRepository extends JpaRepository<Project, Long> {

	boolean existsBySlug(String slug);

	Optional<Project> findBySlug(String slug);

	Optional<Project> findBySlugAndStatus(String slug, ContentStatus status);

	@Query("""
			select p from Project p
			where p.status = com.sreeman.portfolio.common.entity.ContentStatus.PUBLISHED
			order by p.featured desc, p.displayOrder asc, p.publishedAt desc""")
	List<Project> findPublished();

	@Query("""
			select p.slug from Project p
			where p.status = com.sreeman.portfolio.common.entity.ContentStatus.PUBLISHED
			order by p.featured desc, p.displayOrder asc, p.publishedAt desc""")
	List<String> findPublishedSlugs();

	Page<Project> findByTitleContainingIgnoreCase(String q, Pageable pageable);

	Page<Project> findByStatusAndTitleContainingIgnoreCase(ContentStatus status, String q, Pageable pageable);

	long countByStatus(ContentStatus status);
}
