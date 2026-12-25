package com.sreeman.portfolio.modules.contact;

import com.sreeman.portfolio.common.response.PageResponse;
import com.sreeman.portfolio.modules.contact.ContactDtos.ContactMessageResponse;
import com.sreeman.portfolio.modules.contact.ContactDtos.ContactRequest;
import com.sreeman.portfolio.modules.contact.ContactDtos.StateRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ContactController {

	private final ContactService service;

	public ContactController(ContactService service) {
		this.service = service;
	}

	/** Anonymous, CSRF-exempt, rate limited per IP. Always 202 when accepted (including honeypot hits). */
	@PostMapping("/api/public/contact")
	public ResponseEntity<Void> submit(@Valid @RequestBody ContactRequest request, HttpServletRequest http) {
		service.submit(request, http.getRemoteAddr(), http.getHeader(HttpHeaders.USER_AGENT));
		return ResponseEntity.accepted().build();
	}

	@GetMapping("/api/admin/messages")
	public PageResponse<ContactMessageResponse> list(@RequestParam(required = false) ContactMessage.State state,
			Pageable pageable) {
		return service.list(state, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
	}

	@GetMapping("/api/admin/messages/{id}")
	public ContactMessageResponse get(@PathVariable long id) {
		return service.get(id);
	}

	@PatchMapping("/api/admin/messages/{id}")
	public ContactMessageResponse setState(@PathVariable long id, @Valid @RequestBody StateRequest request) {
		return service.setState(id, request.state());
	}

	@DeleteMapping("/api/admin/messages/{id}")
	public ResponseEntity<Void> delete(@PathVariable long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}
}
