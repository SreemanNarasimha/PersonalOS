package com.sreeman.portfolio.modules.blog;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.entity.ContentStatus;
import com.sreeman.portfolio.common.exception.ConflictException;
import com.sreeman.portfolio.common.exception.NotFoundException;
import com.sreeman.portfolio.common.response.PageResponse;
import com.sreeman.portfolio.common.service.PublishableService;
import com.sreeman.portfolio.common.util.Slugs;
import com.sreeman.portfolio.common.util.Text;
import com.sreeman.portfolio.modules.blog.BlogDtos.AdminBlogPost;
import com.sreeman.portfolio.modules.blog.BlogDtos.BlogPostDetail;
import com.sreeman.portfolio.modules.blog.BlogDtos.BlogPostRequest;
import com.sreeman.portfolio.modules.blog.BlogDtos.BlogPostSummary;
import com.sreeman.portfolio.modules.media.MediaService;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BlogService extends PublishableService<BlogPost, AdminBlogPost> {

	private static final int MAX_SLUG = 220;

	private final BlogPostRepository posts;
	private final MediaService media;

	public BlogService(BlogPostRepository posts, MediaService media, ActivityLog activity,
			ApplicationEventPublisher events) {
		super(posts, activity, events);
		this.posts = posts;
		this.media = media;
	}

	// ===== Public =====

	/** Newest first. A small personal blog, so filtering by tag and paging happen in memory. */
	@Transactional(readOnly = true)
	public PageResponse<BlogPostSummary> listPublished(String tag, int page, int size) {
		String wanted = tag == null || tag.isBlank() ? null : tag.trim().toLowerCase(Locale.ROOT);
		List<BlogPostSummary> all = posts.findByStatusOrderByPublishedAtDescIdDesc(ContentStatus.PUBLISHED).stream()
			.filter(p -> wanted == null || p.getTags().contains(wanted))
			.map(BlogPostSummary::of)
			.toList();
		int pageSize = Math.max(1, Math.min(size, 50));
		int from = Math.min(Math.max(page, 0) * pageSize, all.size());
		int to = Math.min(from + pageSize, all.size());
		return new PageResponse<>(all.subList(from, to), Math.max(page, 0), pageSize, all.size(),
				(int) Math.ceil(all.size() / (double) pageSize));
	}

	@Transactional(readOnly = true)
	public BlogPostDetail getPublished(String slug) {
		return posts.findBySlugAndStatus(slug, ContentStatus.PUBLISHED)
			.map(BlogPostDetail::of)
			.orElseThrow(() -> NotFoundException.of("Post", slug));
	}

	@Transactional(readOnly = true)
	public List<String> publishedSlugs() {
		return posts.findByStatusOrderByPublishedAtDescIdDesc(ContentStatus.PUBLISHED).stream()
			.map(BlogPost::getSlug)
			.toList();
	}

	// ===== Admin =====

	@Transactional(readOnly = true)
	public List<AdminBlogPost> listAdmin(ContentStatus status) {
		var list = status == null ? posts.findAllByOrderByUpdatedAtDesc() : posts.findByStatusOrderByUpdatedAtDesc(status);
		return list.stream().map(AdminBlogPost::of).toList();
	}

	@Transactional
	public AdminBlogPost create(BlogPostRequest req) {
		String slug;
		if (req.slug() != null && !req.slug().isBlank()) {
			slug = req.slug();
			if (posts.existsBySlug(slug)) {
				throw new ConflictException("The slug '" + slug + "' is already used by another post.");
			}
		}
		else {
			slug = Slugs.unique(Slugs.slugify(req.title(), MAX_SLUG), MAX_SLUG, posts::existsBySlug);
		}
		BlogPost post = new BlogPost(slug);
		apply(post, req);
		post.setDisplayOrder((int) posts.count());
		posts.save(post);
		activity.record(Action.CREATED, entityType(), post.getId(), post.getTitle() + " created");
		return toAdmin(post);
	}

	@Transactional
	public AdminBlogPost update(long id, BlogPostRequest req) {
		BlogPost post = load(id);
		boolean wasPublished = post.isPublished();
		Set<String> extraTags = new LinkedHashSet<>();
		if (req.slug() != null && !req.slug().isBlank() && !req.slug().equals(post.getSlug())) {
			if (posts.existsBySlug(req.slug())) {
				throw new ConflictException("The slug '" + req.slug() + "' is already used by another post.");
			}
			extraTags.add("post:" + post.getSlug());
			post.setSlug(req.slug());
		}
		apply(post, req);
		activity.record(Action.UPDATED, entityType(), id, post.getTitle() + " updated");
		notifyIfVisible(post, wasPublished, extraTags);
		return toAdmin(post);
	}

	private void apply(BlogPost post, BlogPostRequest req) {
		Set<String> tags = new LinkedHashSet<>();
		if (req.tags() != null) {
			req.tags().forEach(t -> tags.add(t.trim().toLowerCase(Locale.ROOT)));
		}
		post.update(req.title().trim(), req.excerpt().trim(), req.bodyMarkdown().trim(),
				media.resolveImage(req.coverMediaId(), "coverMediaId"), List.copyOf(tags), Text.blankToNull(req.seoTitle()),
				Text.blankToNull(req.seoDescription()));
	}

	@Override
	protected String entityType() {
		return "BLOG_POST";
	}

	@Override
	protected String label(BlogPost p) {
		return p.getTitle();
	}

	@Override
	protected Set<String> cacheTags(BlogPost p) {
		return Set.of("blog", "post:" + p.getSlug());
	}

	@Override
	protected AdminBlogPost toAdmin(BlogPost p) {
		return AdminBlogPost.of(p);
	}
}