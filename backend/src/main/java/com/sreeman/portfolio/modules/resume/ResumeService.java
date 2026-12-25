package com.sreeman.portfolio.modules.resume;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.exception.ConflictException;
import com.sreeman.portfolio.common.exception.FieldValidationException;
import com.sreeman.portfolio.common.exception.NotFoundException;
import com.sreeman.portfolio.common.revalidation.ContentChangedEvent;
import com.sreeman.portfolio.modules.media.MediaAsset;
import com.sreeman.portfolio.modules.media.MediaResponse;
import com.sreeman.portfolio.modules.media.MediaService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ResumeService {

	public record AdminResume(long id, String label, boolean active, MediaResponse file, Instant createdAt) {
	}

	private final ResumeRepository repository;
	private final MediaService media;
	private final ActivityLog activity;
	private final ApplicationEventPublisher events;
	private final TransactionTemplate tx;

	public ResumeService(ResumeRepository repository, MediaService media, ActivityLog activity,
			ApplicationEventPublisher events, TransactionTemplate tx) {
		this.repository = repository;
		this.media = media;
		this.activity = activity;
		this.events = events;
		this.tx = tx;
	}

	@Transactional(readOnly = true)
	public List<AdminResume> list() {
		return repository.findAllByOrderByCreatedAtDesc().stream().map(ResumeService::toDto).toList();
	}

	@Transactional(readOnly = true)
	public boolean available() {
		return repository.existsByActiveTrue();
	}

	public record PublicResume(String label, String url, Instant updatedAt) {
	}

	@Transactional(readOnly = true)
	public Optional<PublicResume> active() {
		return repository.findByActiveTrue().map(r -> new PublicResume(r.getLabel(), r.getFile().getUrl(), r.getUpdatedAt()));
	}

	/** Uploads outside a transaction (network), then records the row. */
	public AdminResume create(MultipartFile file, String label, boolean activate) {
		if (label == null || label.isBlank() || label.length() > 100) {
			throw new FieldValidationException("label", "is required (at most 100 characters)");
		}
		MediaAsset asset = media.upload(file, "RESUME", null);
		return tx.execute(s -> record(label.trim(), asset, activate));
	}

	AdminResume record(String label, MediaAsset asset, boolean activate) {
		Resume resume = new Resume(label, asset, false);
		repository.saveAndFlush(resume);
		if (activate) {
			switchTo(resume);
		}
		activity.record(Action.CREATED, "RESUME", resume.getId(), "Resume “" + label + "” uploaded");
		events.publishEvent(ContentChangedEvent.of("resume", "profile"));
		return toDto(resume);
	}

	@Transactional
	public AdminResume activate(long id) {
		Resume resume = repository.findById(id).orElseThrow(() -> NotFoundException.of("Resume", id));
		switchTo(resume);
		activity.record(Action.PUBLISHED, "RESUME", id, "Resume “" + resume.getLabel() + "” made active");
		events.publishEvent(ContentChangedEvent.of("resume", "profile"));
		return toDto(resume);
	}

	public void delete(long id) {
		MediaAsset asset = tx.execute(s -> remove(id));
		media.deleteStored(asset);
	}

	MediaAsset remove(long id) {
		Resume resume = repository.findById(id).orElseThrow(() -> NotFoundException.of("Resume", id));
		if (resume.isActive()) {
			throw new ConflictException("The active resume cannot be deleted. Activate another one first.");
		}
		repository.delete(resume);
		activity.record(Action.DELETED, "RESUME", id, "Resume “" + resume.getLabel() + "” deleted");
		return resume.getFile();
	}

	/** The partial unique index allows one active row, so the old one is cleared and flushed first. */
	private void switchTo(Resume resume) {
		repository.findByActiveTrue().ifPresent(old -> {
			if (!old.getId().equals(resume.getId())) {
				old.setActive(false);
				repository.flush();
			}
		});
		resume.setActive(true);
		repository.flush();
	}

	private static AdminResume toDto(Resume r) {
		return new AdminResume(r.getId(), r.getLabel(), r.isActive(), MediaResponse.of(r.getFile()), r.getCreatedAt());
	}
}