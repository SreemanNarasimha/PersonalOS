package com.sreeman.portfolio.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminUserDetailsService implements UserDetailsService {

	private final AdminUserRepository users;

	public AdminUserDetailsService(AdminUserRepository users) {
		this.users = users;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String email) {
		return users.findByEmailIgnoreCase(email.trim())
			.map(AdminPrincipal::new)
			.orElseThrow(() -> new UsernameNotFoundException("Unknown admin"));
	}
}
