package com.sreeman.portfolio.modules.skills;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillRepository extends JpaRepository<Skill, Long> {

	List<Skill> findAllByOrderByCategoryAscDisplayOrderAscNameAsc();

	List<Skill> findByVisibleTrueOrderByDisplayOrderAscNameAsc();

	Optional<Skill> findByCategoryAndNameIgnoreCase(Skill.Category category, String name);
}
