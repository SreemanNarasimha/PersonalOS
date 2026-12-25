package com.sreeman.portfolio.security;

import com.sreeman.portfolio.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the single admin account from ADMIN_EMAIL / ADMIN_INITIAL_PASSWORD on
 * first start-up, only while admin_users is empty. There is no sign-up endpoint.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
	static final int MIN_PASSWORD_LENGTH = 12;

	private final AdminUserRepository users;
	private final PasswordEncoder encoder;
	private final AppProperties props;

	public AdminBootstrap(AdminUserRepository users, PasswordEncoder encoder, AppProperties props) {
		this.users = users;
		this.encoder = encoder;
		this.props = props;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (users.count() > 0) {
			return;
		}
		AppProperties.Admin admin = props.admin();
		if (admin == null || isBlank(admin.email()) || isBlank(admin.initialPassword())) {
			log.warn("No admin account exists. Set ADMIN_EMAIL and ADMIN_INITIAL_PASSWORD to create one.");
			return;
		}
		if (admin.initialPassword().length() < MIN_PASSWORD_LENGTH) {
			throw new IllegalStateException(
					"ADMIN_INITIAL_PASSWORD must be at least " + MIN_PASSWORD_LENGTH + " characters long.");
		}
		String displayName = isBlank(admin.displayName()) ? "Admin" : admin.displayName().trim();
		users.save(new AdminUser(admin.email().trim().toLowerCase(), encoder.encode(admin.initialPassword()), displayName));
		log.info("Created the admin account. Change the initial password after the first login.");
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}
