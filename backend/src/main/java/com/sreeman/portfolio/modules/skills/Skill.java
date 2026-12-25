package com.sreeman.portfolio.modules.skills;

import com.sreeman.portfolio.common.entity.BaseEntity;
import com.sreeman.portfolio.modules.media.MediaAsset;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Skills have no draft state: {@code visible} controls whether they appear publicly. */
@Entity
@Table(name = "skills")
public class Skill extends BaseEntity {

	public enum Category {
		LANGUAGE, FRONTEND, BACKEND, DATABASE, DEVOPS_CLOUD, TESTING, TOOLS, CORE_CS, OTHER
	}

	public enum Proficiency {
		FAMILIAR, PROFICIENT, ADVANCED
	}

	@Column(nullable = false, length = 60)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private Category category;

	@Enumerated(EnumType.STRING)
	@Column(length = 12)
	private Proficiency proficiency;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "icon_media_id")
	private MediaAsset icon;

	@Column(name = "icon_key", length = 60)
	private String iconKey;

	@Column(nullable = false)
	private boolean visible = true;

	@Column(name = "display_order", nullable = false)
	private int displayOrder;

	protected Skill() {
	}

	public Skill(int displayOrder) {
		this.displayOrder = displayOrder;
	}

	public void update(String name, Category category, Proficiency proficiency, MediaAsset icon, String iconKey,
			boolean visible) {
		this.name = name;
		this.category = category;
		this.proficiency = proficiency;
		this.icon = icon;
		this.iconKey = iconKey;
		this.visible = visible;
	}

	public void setDisplayOrder(int displayOrder) {
		this.displayOrder = displayOrder;
	}

	public String getName() {
		return name;
	}

	public Category getCategory() {
		return category;
	}

	public Proficiency getProficiency() {
		return proficiency;
	}

	public MediaAsset getIcon() {
		return icon;
	}

	public String getIconKey() {
		return iconKey;
	}

	public boolean isVisible() {
		return visible;
	}

	public int getDisplayOrder() {
		return displayOrder;
	}
}
