package com.sreeman.portfolio.common.activity;

import com.sreeman.portfolio.security.AdminPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Records admin actions for the dashboard's "Recent activity" (FR-A12). */
@Service
public class ActivityLog {

	public enum Action {
		CREATED, UPDATED, PUBLISHED, UNPUBLISHED, ARCHIVED, DELETED, REORDERED, UPLOADED, LOGIN, PASSWORD_CHANGED
	}

	private final AdminActivityRepository repository;

	public ActivityLog(AdminActivityRepository repository) {
		this.repository = repository;
	}

	/** Joins the caller's transaction, so the entry is saved only if the change commits. */
	@Transactional(propagation = Propagation.REQUIRED)
	public void record(Action action, String entityType, Long entityId, String summary) {
		Long adminId = AdminPrincipal.current().map(AdminPrincipal::getId).orElse(null);
		repository.save(new AdminActivity(adminId, action.name(), entityType, entityId, summary));
	}
}
