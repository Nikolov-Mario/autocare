package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.dto.DashboardResponse;
import mk.ukim.finki.autocare.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The admin's landing page. Admin only, by {@code WebSecurityConfig}'s URL rule and here. */
@RestController
@RequestMapping("/api/dashboard")
@PreAuthorize("hasRole('ADMIN')")
public class DashboardRestController {

    private final DashboardService dashboardService;

    public DashboardRestController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * {@code GET /api/dashboard}: today's bookings, the older ones nobody has marked, how many work orders are in the
     * shop in each status, and how many of those have no mechanic. All of it at once, not in pages.
     */
    @GetMapping
    public DashboardResponse getDashboard() {
        return this.dashboardService.getDashboard();
    }
}
