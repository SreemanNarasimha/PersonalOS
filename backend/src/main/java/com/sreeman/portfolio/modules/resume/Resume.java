package com.sreeman.portfolio.modules.resume;

import com.sreeman.portfolio.common.entity.BaseEntity;
import com.sreeman.portfolio.modules.media.MediaAsset;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "resumes")
public class Resume extends BaseEntity {

	@Column(nullable = false, length = 100)
	private String label;

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "media_id")
	private MediaAsset file;

	@Column(nullable = false)
	private boolean active;

	protected Resume() {
	}

	Resume(String label, MediaAsset file, boolean active) {
		this.label = label;
		this.file = file;
		this.active = active;
	}

	public String getLabel() {
		return label;
	}

	public MediaAsset getFile() {
		return file;
	}

	public boolean isActive() {
		return active;
	}

	void setActive(boolean active) {
		this.active = active;
	}
}