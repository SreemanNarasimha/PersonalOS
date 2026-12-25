package com.sreeman.portfolio.modules.github;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GithubSyncLogs extends JpaRepository<GithubSyncLog, Long> {

	boolean existsByStatus(String status);

	Optional<GithubSyncLog> findFirstByStatusInOrderByStartedAtDesc(java.util.Collection<String> statuses);
}