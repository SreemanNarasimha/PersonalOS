package com.sreeman.portfolio.security;

import com.sreeman.portfolio.common.activity.ActivityLog;
import com.sreeman.portfolio.common.activity.ActivityLog.Action;
import com.sreeman.portfolio.common.exception.FieldValidationException;
import com.sreeman.portfolio.common.exception.NotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private final AdminUserRepository users;
	private final PasswordEncoder encoder;
	private final ActivityLog activity;

	public AuthService(AdminUserRepository users, PasswordEncoder encoder, ActivityLog activity) {
		this.users = users;
		this.encoder = encoder;
		this.activity = activity;
	}

	@Transactional
	public AdminUser recordLogin(long adminId) {
		AdminUser user = load(adminId);
		user.recordLogin();
		activity.record(Action.LOGIN, "ADMIN", adminId, user.getDisplayName() + " signed in");
		return user;
	}

	@Transactional(readOnly = true)
	public AdminUser load(long adminId) {
		return users.findById(adminId).orElseThrow(() -> NotFoundException.of("Admin", adminId));
	}

	@Transactional
	public void changePassword(long adminId, String currentPassword, String newPassword) {
		AdminUser user = load(adminId);
		if (!encoder.matches(currentPassword, user.getPasswordHash())) {
			throw new FieldValidationException("currentPassword", "is incorrect");
		}
		if (encoder.matches(newPassword, user.getPasswordHash())) {
			throw new FieldValidationException("newPassword", "must be different from the current password");
		}
		user.changePassword(encoder.encode(newPassword));
		activity.record(Action.PASSWORD_CHANGED, "ADMIN", adminId, "Password changed");
	}
}
