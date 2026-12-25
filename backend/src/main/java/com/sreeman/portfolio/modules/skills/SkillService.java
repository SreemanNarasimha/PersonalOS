package com.sreeman.portfolio.modules.skills;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.exception.ConflictException;
import com.sreeman.portfolio.common.exception.FieldValidationException;
import com.sreeman.portfolio.common.exception.NotFoundException;
import com.sreeman.portfolio.common.revalidation.ContentChangedEvent;
import com.sreeman.portfolio.modules.media.MediaResponse;
import com.sreeman.portfolio.modules.media.MediaService;
import com.sreeman.portfolio.modules.skills.SkillDtos.AdminSkillResponse;
import com.sreeman.portfolio.modules.skills.SkillDtos.SkillGroup;
import com.sreeman.portfolio.modules.skills.SkillDtos.SkillRequest;
import com.sreeman.portfolio.modules.skills.SkillDtos.SkillResponse;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SkillService {

	private static final String TYPE = "SKILL";

	private final SkillRepository repository;
	private final MediaService media;
	private final ActivityLog activity;
	private final ApplicationEventPublisher events;

	public SkillService(SkillRepository repository, MediaService media, ActivityLog activity,
			ApplicationEventPublisher events) {
		this.repository = repository;
		this.media = media;
		this.activity = activity;
		this.events = events;
	}

	/** Visible skills grouped by category, categories in enum order. */
	@Transactional(readOnly = true)
	public List<SkillGroup> publicGroups() {
		Map<Skill.Category, List<SkillResponse>> groups = new EnumMap<>(Skill.Category.class);
		for (Skill s : repository.findByVisibleTrueOrderByDisplayOrderAscNameAsc()) {
			groups.computeIfAbsent(s.getCategory(), c -> new ArrayList<>())
				.add(new SkillResponse(s.getId(), s.getName(), s.getProficiency(), MediaResponse.of(s.getIcon()),
						s.getIconKey()));
		}
		return groups.entrySet().stream().map(e -> new SkillGroup(e.getKey(), e.getValue())).toList();
	}

	@Transactional(readOnly = true)
	public List<AdminSkillResponse> listAdmin() {
		return repository.findAllByOrderByCategoryAscDisplayOrderAscNameAsc().stream()
			.map(AdminSkillResponse::of)
			.toList();
	}

	@Transactional
	public AdminSkillResponse create(SkillRequest req) {
		ensureUnique(req, null);
		Skill skill = new Skill((int) repository.count());
		apply(skill, req);
		repository.save(skill);
		activity.record(Action.CREATED, TYPE, skill.getId(), skill.getName() + " skill added");
		changed();
		return AdminSkillResponse.of(skill);
	}

	@Transactional
	public AdminSkillResponse update(long id, SkillRequest req) {
		Skill skill = load(id);
		ensureUnique(req, id);
		apply(skill, req);
		activity.record(Action.UPDATED, TYPE, id, skill.getName() + " skill updated");
		changed();
		return AdminSkillResponse.of(skill);
	}

	@Transactional
	public void delete(long id) {
		Skill skill = load(id);
		repository.delete(skill);
		activity.record(Action.DELETED, TYPE, id, skill.getName() + " skill deleted");
		changed();
	}

	@Transactional
	public void reorder(List<Long> ids) {
		if (new HashSet<>(ids).size() != ids.size()) {
			throw new FieldValidationException("ids", "must not contain duplicates");
		}
		Map<Long, Skill> byId = repository.findAllById(ids).stream()
			.collect(Collectors.toMap(Skill::getId, Function.identity()));
		if (byId.size() != ids.size()) {
			throw new FieldValidationException("ids", "contains ids that do not exist");
		}
		for (int i = 0; i < ids.size(); i++) {
			byId.get(ids.get(i)).setDisplayOrder(i);
		}
		activity.record(Action.REORDERED, TYPE, null, "skill order changed");
		changed();
	}

	private void apply(Skill skill, SkillRequest req) {
		String iconKey = req.iconKey() == null || req.iconKey().isBlank() ? null : req.iconKey().trim();
		skill.update(req.name().trim(), req.category(), req.proficiency(),
				media.resolveImage(req.iconMediaId(), "iconMediaId"), iconKey, req.visible() == null || req.visible());
	}

	private void ensureUnique(SkillRequest req, Long id) {
		repository.findByCategoryAndNameIgnoreCase(req.category(), req.name().trim())
			.filter(existing -> !existing.getId().equals(id))
			.ifPresent(existing -> {
				throw new ConflictException("A skill named '" + existing.getName() + "' already exists in "
						+ req.category() + ".");
			});
	}

	private Skill load(long id) {
		return repository.findById(id).orElseThrow(() -> NotFoundException.of("Skill", id));
	}

	private void changed() {
		events.publishEvent(ContentChangedEvent.of("skills"));
	}
}
