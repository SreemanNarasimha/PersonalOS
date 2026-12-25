package com.sreeman.portfolio.modules.projects;

import com.sreeman.portfolio.common.entity.BaseEntity;
import com.sreeman.portfolio.modules.media.MediaAsset;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "project_images")
public class ProjectImage extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "project_id", nullable = false)
	private Project project;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "media_id", nullable = false)
	private MediaAsset media;

	@Column(length = 200)
	private String caption;

	@Column(name = "display_order", nullable = false)
	private int displayOrder;

	protected ProjectImage() {
	}

	ProjectImage(Project project, MediaAsset media) {
		this.project = project;
		this.media = media;
	}

	void update(String caption, int displayOrder) {
		this.caption = caption;
		this.displayOrder = displayOrder;
	}

	public MediaAsset getMedia() {
		return media;
	}

	public String getCaption() {
		return caption;
	}

	public int getDisplayOrder() {
		return displayOrder;
	}
}
