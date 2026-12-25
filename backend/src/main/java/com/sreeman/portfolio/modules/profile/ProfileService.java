package com.sreeman.portfolio.modules.profile;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.exception.NotFoundException;
import com.sreeman.portfolio.common.revalidation.ContentChangedEvent;
import com.sreeman.portfolio.modules.media.MediaResponse;
import com.sreeman.portfolio.modules.media.MediaService;
import com.sreeman.portfolio.modules.profile.ProfileDtos.AdminProfileResponse;
import com.sreeman.portfolio.modules.profile.ProfileDtos.ProfileRequest;
import com.sreeman.portfolio.modules.profile.ProfileDtos.PublicProfileResponse;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

	private final ProfileRepository repository;
	private final MediaService media;
	private final com.sreeman.portfolio.modules.resume.ResumeService resumes;
	private final ActivityLog activity;
	private final ApplicationEventPublisher events;

	public ProfileService(ProfileRepository repository, MediaService media,
			com.sreeman.portfolio.modules.resume.ResumeService resumes, ActivityLog activity,
			ApplicationEventPublisher events) {
		this.repository = repository;
		this.media = media;
		this.resumes = resumes;
		this.activity = activity;
		this.events = events;
	}

	/** 404 until the admin saves the profile for the first time. */
	@Transactional(readOnly = true)
	public PublicProfileResponse getPublic() {
		Profile p = load();
		return new PublicProfileResponse(p.getFullName(), p.getHeadline(), p.getShortBio(), p.getAboutMarkdown(),
				p.getLocation(), p.getPublicEmail(), MediaResponse.of(p.getPhoto()), p.getSocialLinks(),
				p.isOpenToWork(), p.getSeoTitle(), p.getSeoDescription(), resumeAvailable());
	}

	@Transactional(readOnly = true)
	public AdminProfileResponse getAdmin() {
		return toAdmin(load());
	}

	@Transactional
	public AdminProfileResponse save(ProfileRequest req) {
		Profile profile = repository.findById(Profile.ID).orElseGet(Profile::new);
		profile.update(req.fullName().trim(), req.headline().trim(), trim(req.shortBio()), trim(req.aboutMarkdown()),
				trim(req.location()), trim(req.publicEmail()), media.resolveImage(req.photoMediaId(), "photoMediaId"),
				req.socialLinks() == null ? List.of() : req.socialLinks(), Boolean.TRUE.equals(req.openToWork()), trim(req.seoTitle()),
				trim(req.seoDescription()));
		// The id is assigned, so a new profile is merged: use the managed instance returned. Flush so updatedAt is current.
		profile = repository.saveAndFlush(profile);
		activity.record(Action.UPDATED, "PROFILE", Profile.ID, "Profile updated");
		events.publishEvent(ContentChangedEvent.of("profile"));
		return toAdmin(profile);
	}

	private Profile load() {
		return repository.findById(Profile.ID).orElseThrow(() -> NotFoundException.of("Profile", Profile.ID));
	}

	private AdminProfileResponse toAdmin(Profile p) {
		return new AdminProfileResponse(p.getFullName(), p.getHeadline(), p.getShortBio(), p.getAboutMarkdown(),
				p.getLocation(), p.getPublicEmail(), MediaResponse.of(p.getPhoto()), p.getSocialLinks(),
				p.isOpenToWork(), p.getSeoTitle(), p.getSeoDescription(), resumeAvailable(), p.getUpdatedAt());
	}

	private boolean resumeAvailable() {
		return resumes.available();
	}

	private static String trim(String s) {
		return s == null || s.isBlank() ? null : s.trim();
	}
}
