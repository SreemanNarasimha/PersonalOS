package com.sreeman.portfolio.security;

import com.sreeman.portfolio.security.AuthDtos.AdminMe;
import com.sreeman.portfolio.security.AuthDtos.ChangePasswordRequest;
import com.sreeman.portfolio.security.AuthDtos.LoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin authentication (API_CONTRACT.md §3, SYSTEM_ARCHITECTURE.md §4). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	private final CsrfAuthenticationStrategy csrfRotation;
	private final CookieCsrfTokenRepository csrfTokenRepository;
	private final LoginRateLimiter rateLimiter;
	private final AuthService authService;
	private final FindByIndexNameSessionRepository<? extends Session> sessions;
	private final SecurityContextHolderStrategy contextHolder = SecurityContextHolder.getContextHolderStrategy();

	public AuthController(AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository, CookieCsrfTokenRepository csrfTokenRepository,
			LoginRateLimiter rateLimiter, AuthService authService,
			FindByIndexNameSessionRepository<? extends Session> sessions) {
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
		this.csrfTokenRepository = csrfTokenRepository;
		this.csrfRotation = new CsrfAuthenticationStrategy(csrfTokenRepository);
		this.csrfRotation.setRequestHandler(new CsrfTokenRequestAttributeHandler());
		this.rateLimiter = rateLimiter;
		this.authService = authService;
		this.sessions = sessions;
	}

	/** Issues the XSRF-TOKEN cookie. */
	@GetMapping("/csrf")
	public ResponseEntity<Void> csrf(CsrfToken token) {
		token.getToken(); // loading the deferred token writes the cookie
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/login")
	public AdminMe login(@Valid @RequestBody LoginRequest body, HttpServletRequest request,
			HttpServletResponse response) {
		String ip = request.getRemoteAddr();
		String email = body.email().trim();
		rateLimiter.check(ip, email);

		Authentication authentication;
		try {
			authentication = authenticationManager
				.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, body.password()));
		}
		catch (AuthenticationException ex) {
			rateLimiter.recordFailure(ip, email);
			throw new InvalidCredentialsException();
		}
		rateLimiter.recordSuccess(email);

		// Prevent session fixation: never reuse a pre-login session id
		if (request.getSession(false) != null) {
			request.changeSessionId();
		}
		SecurityContext context = contextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		contextHolder.setContext(context);
		securityContextRepository.saveContext(context, request, response);

		// Issue a fresh CSRF token bound to the new login
		csrfRotation.onAuthentication(authentication, request, response);
		((CsrfToken) request.getAttribute(CsrfToken.class.getName())).getToken();

		AdminPrincipal principal = (AdminPrincipal) authentication.getPrincipal();
		return AdminMe.of(authService.recordLogin(principal.getId()));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response,
			Authentication authentication) {
		new SecurityContextLogoutHandler().logout(request, response, authentication);
		new CookieClearingLogoutHandler("SESSION").logout(request, response, authentication);
		csrfTokenRepository.saveToken(null, request, response);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/me")
	public AdminMe me(@AuthenticationPrincipal AdminPrincipal principal) {
		return AdminMe.of(authService.load(principal.getId()));
	}

	/** Changes the password and signs out every other session of this admin. */
	@PutMapping("/password")
	public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest body,
			@AuthenticationPrincipal AdminPrincipal principal, HttpServletRequest request) {
		authService.changePassword(principal.getId(), body.currentPassword(), body.newPassword());

		HttpSession current = request.getSession(false);
		String currentId = current == null ? null : current.getId();
		sessions.findByPrincipalName(principal.getUsername()).keySet().stream()
			.filter(id -> !id.equals(currentId))
			.forEach(sessions::deleteById);
		if (current != null) {
			request.changeSessionId();
		}
		return ResponseEntity.noContent().build();
	}
}
