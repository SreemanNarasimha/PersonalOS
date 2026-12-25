package com.sreeman.portfolio.modules.education;

import com.sreeman.portfolio.common.entity.PublishableEntity;
import com.sreeman.portfolio.modules.media.MediaAsset;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "education")
public class Education extends PublishableEntity {

	@Column(nullable = false, length = 200)
	private String institution;

	@Column(nullable = false, length = 150)
	private String degree;

	@Column(name = "field_of_study", length = 150)
	private String fieldOfStudy;

	@Column(name = "start_year", nullable = false)
	private short startYear;

	@Column(name = "end_year")
	private Short endYear;

	@Column(length = 50)
	private String grade;

	@Column(length = 1000)
	private String description;

	@Column(length = 120)
	private String location;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "logo_media_id")
	private MediaAsset logo;

	public void update(String institution, String degree, String fieldOfStudy, int startYear, Integer endYear,
			String grade, String description, String location, MediaAsset logo) {
		this.institution = institution;
		this.degree = degree;
		this.fieldOfStudy = fieldOfStudy;
		this.startYear = (short) startYear;
		this.endYear = endYear == null ? null : endYear.shortValue();
		this.grade = grade;
		this.description = description;
		this.location = location;
		this.logo = logo;
	}

	public String getInstitution() {
		return institution;
	}

	public String getDegree() {
		return degree;
	}

	public String getFieldOfStudy() {
		return fieldOfStudy;
	}

	public int getStartYear() {
		return startYear;
	}

	public Integer getEndYear() {
		return endYear == null ? null : endYear.intValue();
	}

	public String getGrade() {
		return grade;
	}

	public String getDescription() {
		return description;
	}

	public String getLocation() {
		return location;
	}

	public MediaAsset getLogo() {
		return logo;
	}
}
