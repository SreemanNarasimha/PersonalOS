package com.sreeman.portfolio.modules.github;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface GithubRepositories extends JpaRepository<GithubRepository, Long> {

	Optional<GithubRepository> findByGithubId(long githubId);

	List<GithubRepository> findByRemovedAtIsNull();

	@Query("""
			select r from GithubRepository r
			where (:state is null or r.reviewState = :state)
			  and (:forks = true or r.fork = false)
			""")
	Page<GithubRepository> search(String state, boolean forks, Pageable pageable);

	long countByReviewStateAndRemovedAtIsNull(String state);
}