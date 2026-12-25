package com.sreeman.portfolio.modules.profile;

import com.sreeman.portfolio.modules.profile.ProfileDtos.AdminProfileResponse;
import com.sreeman.portfolio.modules.profile.ProfileDtos.ProfileRequest;
import com.sreeman.portfolio.modules.profile.ProfileDtos.PublicProfileResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProfileController {

	private final ProfileService service;

	public ProfileController(ProfileService service) {
		this.service = service;
	}

	@GetMapping("/api/public/profile")
	public PublicProfileResponse publicProfile() {
		return service.getPublic();
	}

	@GetMapping("/api/admin/profile")
	public AdminProfileResponse adminProfile() {
		return service.getAdmin();
	}

	@PutMapping("/api/admin/profile")
	public AdminProfileResponse save(@Valid @RequestBody ProfileRequest request) {
		return service.save(request);
	}
}
