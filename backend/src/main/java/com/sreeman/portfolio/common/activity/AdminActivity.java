package com.sreeman.portfolio.common.activity;

import com.sreeman.portfolio.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "admin_activity")
public class AdminActivity extends BaseEntity {

	@Column(name = "admin_user_id")
	private Long adminUserId;

	@Column(nullable = false, length = 30)
	private String action;

	@Column(name = "entity_type", nullable = false, length = 30)
	private String entityType;

	@Column(name = "entity_id")
	private Long entityId;

	@Column(nullable = false, length = 300)
	private String summary;

	protected AdminActivity() {
	}

	public AdminActivity(Long adminUserId, String action, String entityType, Long entityId, String summary) {
		this.adminUserId = adminUserId;
		this.action = action;
		this.entityType = entityType;
		this.entityId = entityId;
		this.summary = summary.length() > 300 ? summary.substring(0, 297) + "..." : summary;
	}

	public String getAction() {
		return action;
	}

	public String getEntityType() {
		return entityType;
	}

	public Long getEntityId() {
		return entityId;
	}

	public String getSummary() {
		return summary;
	}
}
