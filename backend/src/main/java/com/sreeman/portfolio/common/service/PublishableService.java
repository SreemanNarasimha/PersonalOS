package com.sreeman.portfolio.common.service;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.entity.PublishableEntity;
import com.sreeman.portfolio.common.exception.FieldValidationException;
import com.sreeman.portfolio.common.exception.NotFoundException;
import com.sreeman.portfolio.common.revalidation.ContentChangedEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared lifecycle operations (publish, unpublish, archive, delete, reorder) for
 * DRAFT/PUBLISHED/ARCHIVED content. Every change is written to the activity log,
 * and changes that affect public pages publish a {@link ContentChangedEvent}.
 *
 * @param <E> entity type
 * @param <R> admin response DTO (entities never leave the service layer)
 */
public abstract class PublishableService<E extends PublishableEntity, R> {

	protected final JpaRepository<E, Long> repository;
	protected final ActivityLog activity;
	protected final ApplicationEventPublisher events;

	protected PublishableService(JpaRepository<E, Long> repository, ActivityLog activity,
			ApplicationEventPublisher events) {
		this.repository = repository;
		this.activity = activity;
		this.events = events;
	}

	/** Activity log entity type, e.g. "PROJECT". */
	protected abstract String entityType();

	/** Human label for the activity log, e.g. the project title. */
	protected abstract String label(E entity);

	/** Frontend cache tags affected when this entity changes on the public site. */
	protected abstract Set<String> cacheTags(E entity);

	protected abstract R toAdmin(E entity);

	/** Hook for publish-time rules; throw a ConflictException to block publishing. */
	protected void checkPublishable(E entity) {
	}

	@Transactional(readOnly = true)
	public R get(long id) {
		return toAdmin(load(id));
	}

	@Transactional
	public R publish(long id) {
		E entity = load(id);
		checkPublishable(entity);
		entity.publish();
		activity.record(Action.PUBLISHED, entityType(), id, label(entity) + " published");
		notifyChanged(entity);
		return toAdmin(entity);
	}

	@Transactional
	public R unpublish(long id) {
		E entity = load(id);
		boolean wasPublished = entity.isPublished();
		entity.unpublish();
		activity.record(Action.UNPUBLISHED, entityType(), id, label(entity) + " moved to drafts");
		if (wasPublished) {
			notifyChanged(entity);
		}
		return toAdmin(entity);
	}

	@Transactional
	public R archive(long id) {
		E entity = load(id);
		boolean wasPublished = entity.isPublished();
		entity.archive();
		activity.record(Action.ARCHIVED, entityType(), id, label(entity) + " archived");
		if (wasPublished) {
			notifyChanged(entity);
		}
		return toAdmin(entity);
	}

	@Transactional
	public void delete(long id) {
		E entity = load(id);
		boolean wasPublished = entity.isPublished();
		Set<String> tags = cacheTags(entity);
		String label = label(entity);
		repository.delete(entity);
		activity.record(Action.DELETED, entityType(), id, label + " deleted");
		if (wasPublished) {
			events.publishEvent(new ContentChangedEvent(tags));
		}
	}

	/** Sets display_order from the position of each id in the list. */
	@Transactional
	public void reorder(List<Long> ids) {
		if (new HashSet<>(ids).size() != ids.size()) {
			throw new FieldValidationException("ids", "must not contain duplicates");
		}
		Map<Long, E> byId = repository.findAllById(ids).stream()
			.collect(Collectors.toMap(PublishableEntity::getId, Function.identity()));
		if (byId.size() != ids.size()) {
			throw new FieldValidationException("ids", "contains ids that do not exist");
		}
		boolean anyPublished = false;
		Set<String> tags = new HashSet<>();
		for (int i = 0; i < ids.size(); i++) {
			E entity = byId.get(ids.get(i));
			entity.setDisplayOrder(i);
			if (entity.isPublished()) {
				anyPublished = true;
				tags.addAll(cacheTags(entity));
			}
		}
		activity.record(Action.REORDERED, entityType(), null, entityType().toLowerCase() + " order changed");
		if (anyPublished) {
			events.publishEvent(new ContentChangedEvent(tags));
		}
	}

	protected E load(long id) {
		return repository.findById(id).orElseThrow(() -> NotFoundException.of(displayName(), id));
	}

	protected void notifyChanged(E entity) {
		events.publishEvent(new ContentChangedEvent(cacheTags(entity)));
	}

	/** Publishes a change event if the entity is (or was, before an edit) visible on the public site. */
	protected void notifyIfVisible(E entity, boolean wasPublished, Set<String> extraTags) {
		if (wasPublished || entity.isPublished()) {
			Set<String> tags = new HashSet<>(cacheTags(entity));
			tags.addAll(extraTags);
			events.publishEvent(new ContentChangedEvent(tags));
		}
	}

	private String displayName() {
		String t = entityType().toLowerCase().replace('_', ' ');
		return Character.toUpperCase(t.charAt(0)) + t.substring(1);
	}
}
