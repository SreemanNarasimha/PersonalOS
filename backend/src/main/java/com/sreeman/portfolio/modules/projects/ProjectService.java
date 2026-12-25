package com.sreeman.portfolio.modules.projects;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.exception.ConflictException;
import com.sreeman.portfolio.common.exception.FieldValidationException;
import com.sreeman.portfolio.common.exception.NotFoundException;
import com.sreeman.portfolio.common.response.PageResponse;
import com.sreeman.portfolio.common.service.PublishableService;
import com.sreeman.portfolio.common.util.Slugs;
import com.sreeman.portfolio.modules.media.MediaAsset;
import com.sreeman.portfolio.modules.media.MediaService;
import com.sreeman.portfolio.modules.projects.ProjectDtos.AdminProjectResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.AdminProjectSummary;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ImageItem;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ProjectDetailResponse;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ProjectRequest;
import com.sreeman.portfolio.modules.projects.ProjectDtos.ProjectSummaryResponse;
import com.sreeman.portfolio.modules.technologies.TechnologyService;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectService extends PublishableService<Project, AdminProjectResponse> {

	private static final int MAX_SLUG = 220;

	private final ProjectRepository projects;
	private final TechnologyService technologies;
	private final MediaService media;

	public ProjectService(ProjectRepository projects, TechnologyService technologies, MediaService media,
			ActivityLog activity, ApplicationEventPublisher events) {
		super(projects, activity, events);
		this.projects = projects;
		this.technologies = technologies;
		this.media = media;
	}

	// ===== Public =====

	@Transactional(readOnly = true)
	public List<ProjectSummaryResponse> listPublished(ProjectCategory category, String technologySlug) {
		return projects.findPublished().stream()
			.filter(p -> category == null || p.getCategory() == category)
			.filter(p -> technologySlug == null
					|| p.getTechnologies().stream().anyMatch(t -> t.getSlug().equals(technologySlug)))
			.map(ProjectMapper::toSummary)
			.toList();
	}

	@Transactional(readOnly = true)
	public List<String> publishedSlugs() {
		return projects.findPublishedSlugs();
	}

	@Transactional(readOnly = true)
	public ProjectDetailResponse getPublished(String slug) {
		return projects.findBySlugAndStatus(slug, ContentStatus.PUBLISHED)
			.map(ProjectMapper::toDetail)
			.orElseThrow(() -> NotFoundException.of("Project", slug));
	}

	// ===== Admin =====

	@Transactional(readOnly = true)
	public PageResponse<AdminProjectSummary> search(ContentStatus status, String q, Pageable pageable) {
		String query = q == null ? "" : q.trim();
		var page = status == null ? projects.findByTitleContainingIgnoreCase(query, pageable)
				: projects.findByStatusAndTitleContainingIgnoreCase(status, query, pageable);
		return PageResponse.of(page, ProjectMapper::toAdminSummary);
	}

	@Transactional
	public AdminProjectResponse create(ProjectRequest req) {
		return createLinked(req, null);
	}

	/** Creates a draft; {@code repositoryId} links it to an imported GitHub repository. */
	@Transactional
	public AdminProjectResponse createLinked(ProjectRequest req, Long repositoryId) {
		String slug;
		if (req.slug() != null && !req.slug().isBlank()) {
			slug = req.slug();
			if (projects.existsBySlug(slug)) {
				throw new ConflictException("The slug '" + slug + "' is already used by another project.");
			}
		}
		else {
			slug = Slugs.unique(Slugs.slugify(req.title(), MAX_SLUG), MAX_SLUG, projects::existsBySlug);
		}
		Project project = new Project(req.title().trim(), slug, req.summary().trim(), req.category());
		apply(project, req);
		project.linkRepository(repositoryId);
		project.setDisplayOrder((int) projects.count());
		projects.save(project);
		activity.record(Action.CREATED, entityType(), project.getId(), project.getTitle() + " created");
		return toAdmin(project);
	}

	@Transactional
	public AdminProjectResponse update(long id, ProjectRequest req) {
		Project project = load(id);
		boolean wasPublished = project.isPublished();
		Set<String> extraTags = new HashSet<>();

		if (req.slug() != null && !req.slug().isBlank() && !req.slug().equals(project.getSlug())) {
			if (wasPublished && !req.slugChangeConfirmed()) {
				throw new ConflictException("Changing the slug of a published project breaks existing links. "
						+ "Send confirmSlugChange=true to change it anyway.");
			}
			if (projects.existsBySlug(req.slug())) {
				throw new ConflictException("The slug '" + req.slug() + "' is already used by another project.");
			}
			extraTags.add("project:" + project.getSlug()); // the old URL must disappear too
			project.setSlug(req.slug());
		}
		apply(project, req);
		activity.record(Action.UPDATED, entityType(), id, project.getTitle() + " updated");
		notifyIfVisible(project, wasPublished, extraTags);
		return toAdmin(project);
	}

	@Transactional
	public AdminProjectResponse setFeatured(long id, boolean featured) {
		Project project = load(id);
		project.setFeatured(featured);
		activity.record(Action.UPDATED, entityType(), id,
				project.getTitle() + (featured ? " marked as featured" : " no longer featured"));
		notifyIfVisible(project, project.isPublished(), Set.of());
		return toAdmin(project);
	}

	/** Replaces the screenshot list with the given ordered list. */
	@Transactional
	public AdminProjectResponse replaceImages(long id, List<ImageItem> items) {
		Project project = load(id);
		Set<Long> seen = new HashSet<>();
		for (ImageItem item : items) {
			if (!seen.add(item.mediaId())) {
				throw new FieldValidationException("images", "must not contain the same media twice");
			}
		}
		// Reuse rows for media that stay, so the (project_id, media_id) unique key is never violated
		Map<Long, ProjectImage> existing = new HashMap<>();
		project.getImages().forEach(img -> existing.put(img.getMedia().getId(), img));
		project.getImages().removeIf(img -> !seen.contains(img.getMedia().getId()));

		for (int i = 0; i < items.size(); i++) {
			ImageItem item = items.get(i);
			ProjectImage image = existing.get(item.mediaId());
			if (image == null) {
				MediaAsset asset = media.resolveImage(item.mediaId(), "images[" + i + "].mediaId");
				image = new ProjectImage(project, asset);
				project.getImages().add(image);
			}
			image.update(blankToNull(item.caption()), i);
		}
		project.getImages().sort((a, b) -> Integer.compare(a.getDisplayOrder(), b.getDisplayOrder()));
		projects.flush(); // assigns ids to new image rows before they are returned
		activity.record(Action.UPDATED, entityType(), id, project.getTitle() + " screenshots updated");
		notifyIfVisible(project, project.isPublished(), Set.of());
		return toAdmin(project);
	}

	@Transactional(readOnly = true)
	public boolean isSlugAvailable(String slug, Long excludeId) {
		return projects.findBySlug(slug).map(p -> excludeId != null && p.getId().equals(excludeId)).orElse(true);
	}

	private void apply(Project project, ProjectRequest req) {
		project.updateDetails(req.title().trim(), req.summary().trim(), blankToNull(req.bodyMarkdown()),
				req.category(), blankToNull(req.role()), blankToNull(req.githubUrl()), blankToNull(req.liveUrl()),
				media.resolveImage(req.thumbnailMediaId(), "thumbnailMediaId"), req.startedOn(), req.completedOn(),
				blankToNull(req.seoTitle()), blankToNull(req.seoDescription()));
		project.replaceTechnologies(technologies.resolveAll(req.technologies(), "technologies"));
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.trim();
	}

	// ===== PublishableService hooks =====

	@Override
	protected String entityType() {
		return "PROJECT";
	}

	@Override
	protected String label(Project p) {
		return p.getTitle();
	}

	@Override
	protected Set<String> cacheTags(Project p) {
		return Set.of("projects", "technologies", "project:" + p.getSlug());
	}

	@Override
	protected AdminProjectResponse toAdmin(Project p) {
		return ProjectMapper.toAdmin(p);
	}
}
