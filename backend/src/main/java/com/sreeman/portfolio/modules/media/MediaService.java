package com.sreeman.portfolio.modules.media;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.exception.ConflictException;
import com.sreeman.portfolio.common.exception.FieldValidationException;
import com.sreeman.portfolio.common.exception.NotFoundException;
import com.sreeman.portfolio.common.revalidation.ContentChangedEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MediaService {

	static final long MAX_IMAGE = 5L * 1024 * 1024;
	static final long MAX_PDF = 10L * 1024 * 1024;
	private static final Set<String> PURPOSES = Set.of("PROFILE", "PROJECT", "SKILL", "CERTIFICATE", "LOGO", "RESUME",
			"BLOG", "OTHER");
	private static final Set<String> PDF_PURPOSES = Set.of("RESUME", "CERTIFICATE");

	private final MediaAssetRepository repository;
	private final FileStorage storage;
	private final ActivityLog activity;
	private final ApplicationEventPublisher events;
	private final TransactionTemplate tx;

	public MediaService(MediaAssetRepository repository, FileStorage storage, ActivityLog activity,
			ApplicationEventPublisher events, TransactionTemplate tx) {
		this.repository = repository;
		this.storage = storage;
		this.activity = activity;
		this.events = events;
		this.tx = tx;
	}

	/** Resolves an optional media reference from a request; an unknown id is a 400 on {@code field}. */
	@Transactional(readOnly = true)
	public MediaAsset resolve(Long id, String field) {
		if (id == null) {
			return null;
		}
		return repository.findById(id)
			.orElseThrow(() -> new FieldValidationException(field, "refers to media that does not exist"));
	}

	/** Like {@link #resolve} but also requires an image. */
	@Transactional(readOnly = true)
	public MediaAsset resolveImage(Long id, String field) {
		MediaAsset asset = resolve(id, field);
		if (asset != null && !"IMAGE".equals(asset.getResourceType())) {
			throw new FieldValidationException(field, "must refer to an image");
		}
		return asset;
	}

	/** Validates by content (magic bytes), size and purpose, then stores. Not transactional around the network call. */
	public MediaAsset upload(MultipartFile file, String purpose, String altText) {
		if (file == null || file.isEmpty()) {
			throw new FieldValidationException("file", "is required");
		}
		if (purpose == null || !PURPOSES.contains(purpose)) {
			throw new FieldValidationException("purpose", "must be one of " + PURPOSES);
		}
		byte[] data;
		try {
			data = file.getBytes();
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		String mime = MediaFileTypes.sniff(data);
		if (mime == null) {
			throw new FieldValidationException("file", "must be a JPEG, PNG or WebP image, or a PDF");
		}
		boolean image = !mime.equals("application/pdf");
		if (!image && !PDF_PURPOSES.contains(purpose)) {
			throw new FieldValidationException("file", "PDF is only allowed for resumes and certificates");
		}
		if (image && "RESUME".equals(purpose)) {
			throw new FieldValidationException("file", "a resume must be a PDF");
		}
		if (data.length > (image ? MAX_IMAGE : MAX_PDF)) {
			throw new FieldValidationException("file", image ? "must be 5 MB or smaller" : "must be 10 MB or smaller");
		}
		String alt = altText == null || altText.isBlank() ? null : altText.trim();
		if (image && alt == null) {
			throw new FieldValidationException("altText", "is required for images");
		}
		if (alt != null && alt.length() > 300) {
			throw new FieldValidationException("altText", "must be at most 300 characters");
		}
		Integer width = null;
		Integer height = null;
		if (image && !mime.equals("image/webp")) {
			try {
				BufferedImage img = ImageIO.read(new ByteArrayInputStream(data));
				if (img == null) {
					throw new FieldValidationException("file", "is not a readable image");
				}
				width = img.getWidth();
				height = img.getHeight();
			}
			catch (IOException ex) {
				throw new FieldValidationException("file", "is not a readable image");
			}
		}
		String publicId = UUID.randomUUID().toString().replace("-", "") + "." + MediaFileTypes.extension(mime);
		String url = storage.store(publicId, data, mime, image);
		String original = file.getOriginalFilename();
		if (original != null && original.length() > 255) {
			original = original.substring(0, 255);
		}
		final String originalName = original;
		final Integer w = width;
		final Integer h = height;
		MediaAsset asset = new MediaAsset(storage.provider(), originalName, publicId, url, image ? "IMAGE" : "RAW", mime, purpose,
				data.length, w, h, alt);
		return tx.execute(s -> save(asset));
	}

	MediaAsset save(MediaAsset asset) {
		MediaAsset saved = repository.save(asset);
		activity.record(Action.UPLOADED, "MEDIA", saved.getId(), "Uploaded " + saved.getPurpose().toLowerCase() + " file");
		return saved;
	}

	@Transactional(readOnly = true)
	public Page<MediaAsset> list(String purpose, int page, int size) {
		PageRequest pr = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"));
		return purpose == null || purpose.isBlank() ? repository.findAll(pr) : repository.findByPurpose(purpose, pr);
	}

	@Transactional
	public MediaAsset updateAlt(long id, String altText) {
		MediaAsset asset = repository.findById(id).orElseThrow(() -> NotFoundException.of("Media", id));
		String alt = altText == null || altText.isBlank() ? null : altText.trim();
		if ("IMAGE".equals(asset.getResourceType()) && alt == null) {
			throw new FieldValidationException("altText", "is required for images");
		}
		asset.setAltText(alt);
		events.publishEvent(allContent());
		return asset;
	}

	@Transactional
	public void delete(long id) {
		MediaAsset asset = repository.findById(id).orElseThrow(() -> NotFoundException.of("Media", id));
		if ("RESUME".equals(asset.getPurpose())) {
			throw new ConflictException("Resumes are removed from the Resumes page.");
		}
		repository.delete(asset);
		repository.flush();
		storage.delete(asset.getPublicId(), "IMAGE".equals(asset.getResourceType()));
		activity.record(Action.DELETED, "MEDIA", id, "Deleted media file");
		events.publishEvent(allContent());
	}

	/** Removes a stored file after the row is gone (used by the resume module). */
	public void deleteStored(MediaAsset asset) {
		storage.delete(asset.getPublicId(), "IMAGE".equals(asset.getResourceType()));
	}

	static ContentChangedEvent allContent() {
		return ContentChangedEvent.of("profile", "projects", "skills", "experience", "education", "achievements");
	}
}