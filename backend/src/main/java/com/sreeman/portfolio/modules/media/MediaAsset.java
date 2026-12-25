package com.sreeman.portfolio.modules.media;

import com.sreeman.portfolio.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** An uploaded file stored in Cloudinary. Uploads arrive in Phase 6; content can already reference assets. */
@Entity
@Table(name = "media_assets")
public class MediaAsset extends BaseEntity {

	@Column(nullable = false, length = 20)
	private String provider = "CLOUDINARY";

	@Column(name = "public_id", nullable = false, unique = true, length = 255)
	private String publicId;

	@Column(nullable = false)
	private String url;

	@Column(name = "resource_type", nullable = false, length = 10)
	private String resourceType;

	@Column(name = "mime_type", nullable = false, length = 100)
	private String mimeType;

	@Column(nullable = false, length = 30)
	private String purpose;

	@Column(name = "original_filename", length = 255)
	private String originalFilename;

	@Column(name = "size_bytes", nullable = false)
	private long sizeBytes;

	private Integer width;

	private Integer height;

	@Column(name = "alt_text", length = 300)
	private String altText;

	protected MediaAsset() {
	}

	public MediaAsset(String provider, String originalFilename, String publicId, String url, String resourceType, String mimeType, String purpose,
			long sizeBytes, Integer width, Integer height, String altText) {
		this.provider = provider;
		this.originalFilename = originalFilename;
		this.publicId = publicId;
		this.url = url;
		this.resourceType = resourceType;
		this.mimeType = mimeType;
		this.purpose = purpose;
		this.sizeBytes = sizeBytes;
		this.width = width;
		this.height = height;
		this.altText = altText;
	}

	public String getPublicId() {
		return publicId;
	}

	public long getSizeBytes() {
		return sizeBytes;
	}

	public String getOriginalFilename() {
		return originalFilename;
	}

	public void setAltText(String altText) {
		this.altText = altText;
	}

	public String getUrl() {
		return url;
	}

	public String getResourceType() {
		return resourceType;
	}

	public String getMimeType() {
		return mimeType;
	}

	public Integer getWidth() {
		return width;
	}

	public Integer getHeight() {
		return height;
	}

	public String getAltText() {
		return altText;
	}

	public String getPurpose() {
		return purpose;
	}
}
