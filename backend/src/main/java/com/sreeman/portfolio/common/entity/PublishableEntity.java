package com.sreeman.portfolio.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import com.sreeman.portfolio.common.util.Times;

/** Content with DRAFT → PUBLISHED → ARCHIVED lifecycle and manual ordering. */
@MappedSuperclass
public abstract class PublishableEntity extends BaseEntity {

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private ContentStatus status = ContentStatus.DRAFT;

	@Column(name = "published_at")
	private Instant publishedAt;

	@Column(name = "display_order", nullable = false)
	private int displayOrder;

	public void publish() {
		status = ContentStatus.PUBLISHED;
		if (publishedAt == null) {
			publishedAt = Times.now();
		}
	}

	public void unpublish() {
		status = ContentStatus.DRAFT;
	}

	public void archive() {
		status = ContentStatus.ARCHIVED;
	}

	public boolean isPublished() {
		return status == ContentStatus.PUBLISHED;
	}

	public ContentStatus getStatus() {
		return status;
	}

	public Instant getPublishedAt() {
		return publishedAt;
	}

	public int getDisplayOrder() {
		return displayOrder;
	}

	public void setDisplayOrder(int displayOrder) {
		this.displayOrder = displayOrder;
	}
}
