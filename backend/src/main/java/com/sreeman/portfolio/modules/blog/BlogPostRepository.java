package com.sreeman.portfolio.modules.blog;

import com.sreeman.portfolio.common.entity.ContentStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlogPostRepository extends JpaRepository<BlogPost, Long> {

	List<BlogPost> findByStatusOrderByPublishedAtDescIdDesc(ContentStatus status);

	Optional<BlogPost> findBySlugAndStatus(String slug, ContentStatus status);

	boolean existsBySlug(String slug);

	List<BlogPost> findAllByOrderByUpdatedAtDesc();

	List<BlogPost> findByStatusOrderByUpdatedAtDesc(ContentStatus status);
}