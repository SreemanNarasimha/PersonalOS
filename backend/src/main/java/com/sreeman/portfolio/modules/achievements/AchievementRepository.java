package com.sreeman.portfolio.modules.achievements;

import com.sreeman.portfolio.common.entity.ContentStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AchievementRepository extends JpaRepository<Achievement, Long> {

	List<Achievement> findByStatusOrderByIssuedOnDescIdDesc(ContentStatus status);

	List<Achievement> findByStatusAndTypeOrderByIssuedOnDescIdDesc(ContentStatus status, Achievement.Type type);

	List<Achievement> findAllByOrderByDisplayOrderAscIssuedOnDesc();

	List<Achievement> findByStatusOrderByDisplayOrderAscIssuedOnDesc(ContentStatus status);

	long countByStatus(ContentStatus status);
}
