package com.sreeman.portfolio.modules.technologies;

import com.sreeman.portfolio.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Shared catalogue of technology names used by projects and experience. */
@Entity
@Table(name = "technologies")
public class Technology extends BaseEntity {

	@Column(nullable = false, length = 60)
	private String name;

	@Column(nullable = false, unique = true, length = 70)
	private String slug;

	protected Technology() {
	}

	public Technology(String name, String slug) {
		this.name = name;
		this.slug = slug;
	}

	public String getName() {
		return name;
	}

	public String getSlug() {
		return slug;
	}
}
