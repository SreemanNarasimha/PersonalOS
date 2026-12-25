package com.sreeman.portfolio.modules.education;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.service.PublishableService;
import com.sreeman.portfolio.common.util.Text;
import com.sreeman.portfolio.modules.education.EducationDtos.AdminEducationResponse;
import com.sreeman.portfolio.modules.education.EducationDtos.EducationRequest;
import com.sreeman.portfolio.modules.education.EducationDtos.EducationResponse;
import com.sreeman.portfolio.modules.media.MediaService;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EducationService extends PublishableService<Education, AdminEducationResponse> {

	private final EducationRepository education;
	private final MediaService media;

	public EducationService(EducationRepository education, MediaService media, ActivityLog activity,
			ApplicationEventPublisher events) {
		super(education, activity, events);
		this.education = education;
		this.media = media;
	}

	@Transactional(readOnly = true)
	public List<EducationResponse> listPublished() {
		return education.findByStatusOrderByDisplayOrderAscStartYearDesc(ContentStatus.PUBLISHED).stream()
			.map(EducationResponse::of)
			.toList();
	}

	@Transactional(readOnly = true)
	public List<AdminEducationResponse> listAdmin(ContentStatus status) {
		var list = status == null ? education.findAllByOrderByDisplayOrderAscStartYearDesc()
				: education.findByStatusOrderByDisplayOrderAscStartYearDesc(status);
		return list.stream().map(AdminEducationResponse::of).toList();
	}

	@Transactional
	public AdminEducationResponse create(EducationRequest req) {
		Education e = new Education();
		apply(e, req);
		e.setDisplayOrder((int) education.count());
		education.save(e);
		activity.record(Action.CREATED, entityType(), e.getId(), label(e) + " created");
		return toAdmin(e);
	}

	@Transactional
	public AdminEducationResponse update(long id, EducationRequest req) {
		Education e = load(id);
		apply(e, req);
		activity.record(Action.UPDATED, entityType(), id, label(e) + " updated");
		notifyIfVisible(e, e.isPublished(), Set.of());
		return toAdmin(e);
	}

	private void apply(Education e, EducationRequest req) {
		e.update(req.institution().trim(), req.degree().trim(), Text.blankToNull(req.fieldOfStudy()), req.startYear(),
				req.endYear(), Text.blankToNull(req.grade()), Text.blankToNull(req.description()),
				Text.blankToNull(req.location()), media.resolveImage(req.logoMediaId(), "logoMediaId"));
	}

	@Override
	protected String entityType() {
		return "EDUCATION";
	}

	@Override
	protected String label(Education e) {
		return e.getDegree() + ", " + e.getInstitution();
	}

	@Override
	protected Set<String> cacheTags(Education e) {
		return Set.of("education");
	}

	@Override
	protected AdminEducationResponse toAdmin(Education e) {
		return AdminEducationResponse.of(e);
	}
}
