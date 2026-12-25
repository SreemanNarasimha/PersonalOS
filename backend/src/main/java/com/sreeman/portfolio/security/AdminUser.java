package com.sreeman.portfolio.security;

import com.sreeman.portfolio.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import com.sreeman.portfolio.common.util.Times;

@Entity
@Table(name = "admin_users")
public class AdminUser extends BaseEntity {

	@Column(nullable = false, unique = true, length = 254)
	private String email;

	@Column(name = "password_hash", nullable = false, length = 100)
	private String passwordHash;

	@Column(name = "display_name", nullable = false, length = 100)
	private String displayName;

	@Column(nullable = false, length = 20)
	private String role = "ADMIN";

	@Column(name = "last_login_at")
	private Instant lastLoginAt;

	@Column(name = "password_changed_at")
	private Instant passwordChangedAt;

	protected AdminUser() {
	}

	public AdminUser(String email, String passwordHash, String displayName) {
		this.email = email;
		this.passwordHash = passwordHash;
		this.displayName = displayName;
	}

	public void recordLogin() {
		lastLoginAt = Times.now();
	}

	public void changePassword(String newHash) {
		passwordHash = newHash;
		passwordChangedAt = Times.now();
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getRole() {
		return role;
	}

	public Instant getLastLoginAt() {
		return lastLoginAt;
	}
}
