package com.sreeman.portfolio.modules.dashboard;

import com.sreeman.portfolio.common.response.PageResponse;
import com.sreeman.portfolio.modules.dashboard.DashboardDtos.ActivityResponse;
import com.sreeman.portfolio.modules.dashboard.DashboardDtos.DashboardSummary;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {

	private final DashboardService service;

	public DashboardController(DashboardService service) {
		this.service = service;
	}

	@GetMapping("/api/admin/dashboard")
	public DashboardSummary dashboard() {
		return service.summary();
	}

	/** Always newest first; any sort parameter is ignored. */
	@GetMapping("/api/admin/activity")
	public PageResponse<ActivityResponse> activity(Pageable pageable) {
		return service.activity(PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
	}
}
