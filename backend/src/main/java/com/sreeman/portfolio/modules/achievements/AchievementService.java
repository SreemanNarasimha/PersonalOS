package com.sreeman.portfolio.modules.achievements;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.service.PublishableService;
import com.sreeman.portfolio.common.util.Text;
import com.sreeman.portfolio.modules.achievements.AchievementDtos.AchievementRequest;
import com.sreeman.portfolio.modules.achievements.AchievementDtos.AchievementResponse;
import com.sreeman.portfolio.modules.achievements.AchievementDtos.AdminAchievementResponse;
import com.sreeman.portfolio.modules.media.MediaService;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AchievementService extends PublishableService<Achievement, AdminAchievementResponse> {

	private final AchievementRepository achievements;
	private final MediaService media;

	public AchievementService(AchievementRepository achievements, MediaService media, ActivityLog activity,
			ApplicationEventPublisher events) {
		super(achievements, activity, events);
		this.achievements = achievements;
		this.media = media;
	}

	@Transactional(readOnly = true)
	public List<AchievementResponse> listPublished(Achievement.Type type) {
		var list = type == null ? achievements.findByStatusOrderByIssuedOnDescIdDesc(ContentStatus.PUBLISHED)
				: achievements.findByStatusAndTypeOrderByIssuedOnDescIdDesc(ContentStatus.PUBLISHED, type);
		return list.stream().map(AchievementResponse::of).toList();
	}

	@Transactional(readOnly = true)
	public List<AdminAchievementResponse> listAdmin(ContentStatus status) {
		var list = status == null ? achievements.findAllByOrderByDisplayOrderAscIssuedOnDesc()
				: achievements.findByStatusOrderByDisplayOrderAscIssuedOnDesc(status);
		return list.stream().map(AdminAchievementResponse::of).toList();
	}

	@Transactional
	public AdminAchievementResponse create(AchievementRequest req) {
		Achievement a = new Achievement();
		apply(a, req);
		a.setDisplayOrder((int) achievements.count());
		achievements.save(a);
		activity.record(Action.CREATED, entityType(), a.getId(), a.getTitle() + " created");
		return toAdmin(a);
	}

	@Transactional
	public AdminAchievementResponse update(long id, AchievementRequest req) {
		Achievement a = load(id);
		apply(a, req);
		activity.record(Action.UPDATED, entityType(), id, a.getTitle() + " updated");
		notifyIfVisible(a, a.isPublished(), Set.of());
		return toAdmin(a);
	}

	private void apply(Achievement a, AchievementRequest req) {
		a.update(req.title().trim(), req.type(), req.issuer().trim(), req.issuedOn(), req.expiresOn(),
				Text.blankToNull(req.credentialId()), Text.blankToNull(req.credentialUrl()),
				Text.blankToNull(req.description()), media.resolve(req.certificateMediaId(), "certificateMediaId"));
	}

	@Override
	protected String entityType() {
		return "ACHIEVEMENT";
	}

	@Override
	protected String label(Achievement a) {
		return a.getTitle();
	}

	@Override
	protected Set<String> cacheTags(Achievement a) {
		return Set.of("achievements");
	}

	@Override
	protected AdminAchievementResponse toAdmin(Achievement a) {
		return AdminAchievementResponse.of(a);
	}
}
