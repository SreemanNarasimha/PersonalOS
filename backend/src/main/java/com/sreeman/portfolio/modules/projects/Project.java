package com.sreeman.portfolio.modules.projects;

import com.sreeman.portfolio.common.entity.PublishableEntity;
import com.sreeman.portfolio.modules.media.MediaAsset;
import com.sreeman.portfolio.modules.technologies.Technology;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "projects")
public class Project extends PublishableEntity {

	@Column(nullable = false, length = 200)
	private String title;

	@Column(nullable = false, unique = true, length = 220)
	private String slug;

	@Column(nullable = false, length = 300)
	private String summary;

	@Column(name = "body_markdown")
	private String bodyMarkdown;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private ProjectCategory category;

	@Column(length = 120)
	private String role;

	@Column(name = "github_url")
	private String githubUrl;

	@Column(name = "live_url")
	private String liveUrl;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "thumbnail_media_id")
	private MediaAsset thumbnail;

	@Column(nullable = false)
	private boolean featured;

	@Column(name = "started_on")
	private LocalDate startedOn;

	@Column(name = "completed_on")
	private LocalDate completedOn;

	/** Set by GitHub import (Phase 8); never written by the content editor. */
	@Column(name = "github_repository_id")
	private Long githubRepositoryId;

	@Column(name = "seo_title", length = 70)
	private String seoTitle;

	@Column(name = "seo_description", length = 160)
	private String seoDescription;

	@ManyToMany
	@JoinTable(name = "project_technologies", joinColumns = @JoinColumn(name = "project_id"),
			inverseJoinColumns = @JoinColumn(name = "technology_id"))
	@OrderColumn(name = "display_order")
	private List<Technology> technologies = new ArrayList<>();

	@OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("displayOrder ASC")
	private List<ProjectImage> images = new ArrayList<>();

	protected Project() {
	}

	public Project(String title, String slug, String summary, ProjectCategory category) {
		this.title = title;
		this.slug = slug;
		this.summary = summary;
		this.category = category;
	}

	public void updateDetails(String title, String summary, String bodyMarkdown, ProjectCategory category, String role,
			String githubUrl, String liveUrl, MediaAsset thumbnail, LocalDate startedOn, LocalDate completedOn,
			String seoTitle, String seoDescription) {
		this.title = title;
		this.summary = summary;
		this.bodyMarkdown = bodyMarkdown;
		this.category = category;
		this.role = role;
		this.githubUrl = githubUrl;
		this.liveUrl = liveUrl;
		this.thumbnail = thumbnail;
		this.startedOn = startedOn;
		this.completedOn = completedOn;
		this.seoTitle = seoTitle;
		this.seoDescription = seoDescription;
	}

	/**
	 * Replaces the technology list. A new list instance makes Hibernate delete and
	 * re-insert the join rows, which avoids primary-key clashes when reordering.
	 */
	public void replaceTechnologies(List<Technology> newTechnologies) {
		this.technologies = new ArrayList<>(newTechnologies);
	}

	public void setSlug(String slug) {
		this.slug = slug;
	}

	public void setFeatured(boolean featured) {
		this.featured = featured;
	}

	public String getTitle() {
		return title;
	}

	public String getSlug() {
		return slug;
	}

	public String getSummary() {
		return summary;
	}

	public String getBodyMarkdown() {
		return bodyMarkdown;
	}

	public ProjectCategory getCategory() {
		return category;
	}

	public String getRole() {
		return role;
	}

	public String getGithubUrl() {
		return githubUrl;
	}

	public String getLiveUrl() {
		return liveUrl;
	}

	public MediaAsset getThumbnail() {
		return thumbnail;
	}

	public boolean isFeatured() {
		return featured;
	}

	public LocalDate getStartedOn() {
		return startedOn;
	}

	public LocalDate getCompletedOn() {
		return completedOn;
	}

	void linkRepository(Long repositoryId) {
		this.githubRepositoryId = repositoryId;
	}

	public Long getGithubRepositoryId() {
		return githubRepositoryId;
	}

	public String getSeoTitle() {
		return seoTitle;
	}

	public String getSeoDescription() {
		return seoDescription;
	}

	public List<Technology> getTechnologies() {
		return technologies;
	}

	public List<ProjectImage> getImages() {
		return images;
	}
}
