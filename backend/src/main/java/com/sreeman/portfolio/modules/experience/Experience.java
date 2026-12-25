package com.sreeman.portfolio.modules.experience;

import com.sreeman.portfolio.common.entity.PublishableEntity;
import com.sreeman.portfolio.modules.media.MediaAsset;
import com.sreeman.portfolio.modules.technologies.Technology;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "experience")
public class Experience extends PublishableEntity {

	public enum EmploymentType {
		INTERNSHIP, FULL_TIME, PART_TIME, CONTRACT, FREELANCE
	}

	public enum WorkMode {
		ONSITE, REMOTE, HYBRID
	}

	@Column(nullable = false, length = 150)
	private String company;

	@Column(name = "role_title", nullable = false, length = 150)
	private String roleTitle;

	@Enumerated(EnumType.STRING)
	@Column(name = "employment_type", nullable = false, length = 15)
	private EmploymentType employmentType;

	@Column(length = 120)
	private String location;

	@Enumerated(EnumType.STRING)
	@Column(name = "work_mode", length = 10)
	private WorkMode workMode;

	@Column(name = "start_date", nullable = false)
	private LocalDate startDate;

	@Column(name = "end_date")
	private LocalDate endDate;

	@Column(name = "description_markdown")
	private String descriptionMarkdown;

	@Column(name = "company_url")
	private String companyUrl;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "logo_media_id")
	private MediaAsset logo;

	@ManyToMany
	@JoinTable(name = "experience_technologies", joinColumns = @JoinColumn(name = "experience_id"),
			inverseJoinColumns = @JoinColumn(name = "technology_id"))
	@OrderColumn(name = "display_order")
	private List<Technology> technologies = new ArrayList<>();

	public void update(String company, String roleTitle, EmploymentType employmentType, String location,
			WorkMode workMode, LocalDate startDate, LocalDate endDate, String descriptionMarkdown, String companyUrl,
			MediaAsset logo, List<Technology> technologies) {
		this.company = company;
		this.roleTitle = roleTitle;
		this.employmentType = employmentType;
		this.location = location;
		this.workMode = workMode;
		this.startDate = startDate;
		this.endDate = endDate;
		this.descriptionMarkdown = descriptionMarkdown;
		this.companyUrl = companyUrl;
		this.logo = logo;
		this.technologies = new ArrayList<>(technologies); // new instance → join rows recreated
	}

	public boolean isCurrent() {
		return endDate == null;
	}

	public String getCompany() {
		return company;
	}

	public String getRoleTitle() {
		return roleTitle;
	}

	public EmploymentType getEmploymentType() {
		return employmentType;
	}

	public String getLocation() {
		return location;
	}

	public WorkMode getWorkMode() {
		return workMode;
	}

	public LocalDate getStartDate() {
		return startDate;
	}

	public LocalDate getEndDate() {
		return endDate;
	}

	public String getDescriptionMarkdown() {
		return descriptionMarkdown;
	}

	public String getCompanyUrl() {
		return companyUrl;
	}

	public MediaAsset getLogo() {
		return logo;
	}

	public List<Technology> getTechnologies() {
		return technologies;
	}
}
