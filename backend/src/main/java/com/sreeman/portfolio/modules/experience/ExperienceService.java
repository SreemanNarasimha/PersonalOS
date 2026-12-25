package com.sreeman.portfolio.modules.experience;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.service.PublishableService;
import com.sreeman.portfolio.common.util.Text;
import com.sreeman.portfolio.modules.experience.ExperienceDtos.AdminExperienceResponse;
import com.sreeman.portfolio.modules.experience.ExperienceDtos.ExperienceRequest;
import com.sreeman.portfolio.modules.experience.ExperienceDtos.ExperienceResponse;
import com.sreeman.portfolio.modules.media.MediaService;
import com.sreeman.portfolio.modules.technologies.TechnologyService;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExperienceService extends PublishableService<Experience, AdminExperienceResponse> {

	private final ExperienceRepository experience;
	private final MediaService media;
	private final TechnologyService technologies;

	public ExperienceService(ExperienceRepository experience, MediaService media, TechnologyService technologies,
			ActivityLog activity, ApplicationEventPublisher events) {
		super(experience, activity, events);
		this.experience = experience;
		this.media = media;
		this.technologies = technologies;
	}

	@Transactional(readOnly = true)
	public List<ExperienceResponse> listPublished() {
		return experience.findPublished().stream().map(ExperienceResponse::of).toList();
	}

	@Transactional(readOnly = true)
	public List<AdminExperienceResponse> listAdmin(ContentStatus status) {
		var list = status == null ? experience.findAllByOrderByDisplayOrderAscStartDateDesc()
				: experience.findByStatusOrderByDisplayOrderAscStartDateDesc(status);
		return list.stream().map(AdminExperienceResponse::of).toList();
	}

	@Transactional
	public AdminExperienceResponse create(ExperienceRequest req) {
		Experience e = new Experience();
		apply(e, req);
		e.setDisplayOrder((int) experience.count());
		experience.save(e);
		activity.record(Action.CREATED, entityType(), e.getId(), label(e) + " created");
		return toAdmin(e);
	}

	@Transactional
	public AdminExperienceResponse update(long id, ExperienceRequest req) {
		Experience e = load(id);
		apply(e, req);
		activity.record(Action.UPDATED, entityType(), id, label(e) + " updated");
		notifyIfVisible(e, e.isPublished(), Set.of());
		return toAdmin(e);
	}

	private void apply(Experience e, ExperienceRequest req) {
		e.update(req.company().trim(), req.roleTitle().trim(), req.employmentType(), Text.blankToNull(req.location()),
				req.workMode(), req.startDate(), req.endDate(), Text.blankToNull(req.descriptionMarkdown()),
				Text.blankToNull(req.companyUrl()), media.resolveImage(req.logoMediaId(), "logoMediaId"),
				technologies.resolveAll(req.technologies(), "technologies"));
	}

	@Override
	protected String entityType() {
		return "EXPERIENCE";
	}

	@Override
	protected String label(Experience e) {
		return e.getRoleTitle() + " at " + e.getCompany();
	}

	@Override
	protected Set<String> cacheTags(Experience e) {
		return Set.of("experience");
	}

	@Override
	protected AdminExperienceResponse toAdmin(Experience e) {
		return AdminExperienceResponse.of(e);
	}
}
