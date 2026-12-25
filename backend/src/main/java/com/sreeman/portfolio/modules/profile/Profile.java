package com.sreeman.portfolio.modules.profile;

import com.sreeman.portfolio.modules.media.MediaAsset;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import com.sreeman.portfolio.common.util.Times;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Singleton row (id = 1) holding the owner's public profile. */
@Entity
@Table(name = "profile")
public class Profile {

	public static final long ID = 1L;

	@Id
	private Long id = ID;

	@Column(name = "full_name", nullable = false, length = 120)
	private String fullName;

	@Column(nullable = false, length = 200)
	private String headline;

	@Column(name = "short_bio", length = 500)
	private String shortBio;

	@Column(name = "about_markdown")
	private String aboutMarkdown;

	@Column(length = 120)
	private String location;

	@Column(name = "public_email", length = 254)
	private String publicEmail;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "photo_media_id")
	private MediaAsset photo;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "social_links", nullable = false, columnDefinition = "jsonb")
	private List<SocialLink> socialLinks = new ArrayList<>();

	@Column(name = "seo_title", length = 70)
	private String seoTitle;

	@Column(name = "seo_description", length = 160)
	private String seoDescription;

	@Column(name = "open_to_work", nullable = false)
	private boolean openToWork;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@PrePersist
	void onCreate() {
		createdAt = Times.now();
		updatedAt = createdAt;
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Times.now();
	}

	public void update(String fullName, String headline, String shortBio, String aboutMarkdown, String location,
			String publicEmail, MediaAsset photo, List<SocialLink> socialLinks, boolean openToWork, String seoTitle,
			String seoDescription) {
		this.fullName = fullName;
		this.headline = headline;
		this.shortBio = shortBio;
		this.aboutMarkdown = aboutMarkdown;
		this.location = location;
		this.publicEmail = publicEmail;
		this.photo = photo;
		this.socialLinks = new ArrayList<>(socialLinks);
		this.openToWork = openToWork;
		this.seoTitle = seoTitle;
		this.seoDescription = seoDescription;
	}

	public String getFullName() {
		return fullName;
	}

	public String getHeadline() {
		return headline;
	}

	public String getShortBio() {
		return shortBio;
	}

	public String getAboutMarkdown() {
		return aboutMarkdown;
	}

	public String getLocation() {
		return location;
	}

	public String getPublicEmail() {
		return publicEmail;
	}

	public MediaAsset getPhoto() {
		return photo;
	}

	public List<SocialLink> getSocialLinks() {
		return socialLinks;
	}

	public String getSeoTitle() {
		return seoTitle;
	}

	public String getSeoDescription() {
		return seoDescription;
	}

	public boolean isOpenToWork() {
		return openToWork;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
