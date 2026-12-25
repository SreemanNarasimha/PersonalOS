package com.sreeman.portfolio.modules.achievements;

import com.sreeman.portfolio.common.entity.PublishableEntity;
import com.sreeman.portfolio.modules.media.MediaAsset;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "achievements")
public class Achievement extends PublishableEntity {

	public enum Type {
		CERTIFICATION, AWARD, HACKATHON, COMPETITION, ACADEMIC, OTHER
	}

	@Column(nullable = false, length = 200)
	private String title;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Type type;

	@Column(nullable = false, length = 150)
	private String issuer;

	@Column(name = "issued_on", nullable = false)
	private LocalDate issuedOn;

	@Column(name = "expires_on")
	private LocalDate expiresOn;

	@Column(name = "credential_id", length = 120)
	private String credentialId;

	@Column(name = "credential_url")
	private String credentialUrl;

	@Column(length = 1000)
	private String description;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "certificate_media_id")
	private MediaAsset certificate;

	public void update(String title, Type type, String issuer, LocalDate issuedOn, LocalDate expiresOn,
			String credentialId, String credentialUrl, String description, MediaAsset certificate) {
		this.title = title;
		this.type = type;
		this.issuer = issuer;
		this.issuedOn = issuedOn;
		this.expiresOn = expiresOn;
		this.credentialId = credentialId;
		this.credentialUrl = credentialUrl;
		this.description = description;
		this.certificate = certificate;
	}

	public String getTitle() {
		return title;
	}

	public Type getType() {
		return type;
	}

	public String getIssuer() {
		return issuer;
	}

	public LocalDate getIssuedOn() {
		return issuedOn;
	}

	public LocalDate getExpiresOn() {
		return expiresOn;
	}

	public String getCredentialId() {
		return credentialId;
	}

	public String getCredentialUrl() {
		return credentialUrl;
	}

	public String getDescription() {
		return description;
	}

	public MediaAsset getCertificate() {
		return certificate;
	}
}
