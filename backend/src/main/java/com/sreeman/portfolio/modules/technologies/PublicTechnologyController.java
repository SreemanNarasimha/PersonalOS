package com.sreeman.portfolio.modules.technologies;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PublicTechnologyController {

	private final TechnologyService service;

	public PublicTechnologyController(TechnologyService service) {
		this.service = service;
	}

	/** Technologies used by published projects (filter chips). */
	@GetMapping("/api/public/technologies")
	public List<TechnologyResponse> list() {
		return service.usedByPublishedProjects();
	}
}
