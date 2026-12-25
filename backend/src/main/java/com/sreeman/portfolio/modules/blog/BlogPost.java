package com.sreeman.portfolio.modules.blog;

import com.sreeman.portfolio.common.entity.PublishableEntity;
import com.sreeman.portfolio.modules.media.MediaAsset;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "blog_posts")
public class BlogPost extends PublishableEntity {

	@Column(nullable = false, length = 200)
	private String title;

	@Column(nullable = false, unique = true, length = 220)
	private String slug;

	@Column(nullable = false, length = 300)
	private String excerpt;

	@Column(name = "body_markdown", nullable = false)
	private String bodyMarkdown;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "cover_media_id")
	private MediaAsset cover;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false)
	private List<String> tags = new ArrayList<>();

	@Column(name = "reading_minutes", nullable = false)
	private int readingMinutes = 1;

	@Column(name = "seo_title", length = 70)
	private String seoTitle;

	@Column(name = "seo_description", length = 160)
	private String seoDescription;

	protected BlogPost() {
	}

	public BlogPost(String slug) {
		this.slug = slug;
	}

	public void update(String title, String excerpt, String bodyMarkdown, MediaAsset cover, List<String> tags,
			String seoTitle, String seoDescription) {
		this.title = title;
		this.excerpt = excerpt;
		this.bodyMarkdown = bodyMarkdown;
		this.cover = cover;
		this.tags = new ArrayList<>(tags);
		this.seoTitle = seoTitle;
		this.seoDescription = seoDescription;
		this.readingMinutes = Math.max(1, (int) Math.ceil(bodyMarkdown.trim().split("\\s+").length / 200.0));
	}

	public void setSlug(String slug) {
		this.slug = slug;
	}

	public String getTitle() {
		return title;
	}

	public String getSlug() {
		return slug;
	}

	public String getExcerpt() {
		return excerpt;
	}

	public String getBodyMarkdown() {
		return bodyMarkdown;
	}

	public MediaAsset getCover() {
		return cover;
	}

	public List<String> getTags() {
		return tags;
	}

	public int getReadingMinutes() {
		return readingMinutes;
	}

	public String getSeoTitle() {
		return seoTitle;
	}

	public String getSeoDescription() {
		return seoDescription;
	}
}