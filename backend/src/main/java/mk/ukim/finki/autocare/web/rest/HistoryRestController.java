package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.dto.HistoryResponse;
import mk.ukim.finki.autocare.service.HistoryService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * The admin's service history of the whole shop. Admin only, by {@code WebSecurityConfig}'s URL rule and here. The
 * history of one vehicle, which mechanics can see too, is in {@link VehicleRestController}.
 */
@RestController
@RequestMapping("/api/history")
@PreAuthorize("hasRole('ADMIN')")
public class HistoryRestController {

    private final HistoryService historyService;

    public HistoryRestController(HistoryService historyService) {
        this.historyService = historyService;
    }

    /**
     * {@code GET /api/history?from=2026-01-01&to=2026-12-31&mechanicId=2&makeId=5&search=плочки&page=0&sort=plate,asc}:
     * the completed work orders, 20 per page. Every filter is optional, and they work together. The dates are
     * completion dates by the shop's clock, both included. Every word of the search has to be in the plate, the reason,
     * the work done or the name of a part. The last completed is first unless {@code sort} names {@code completedAt},
     * {@code plate}, {@code make}, {@code mechanic} or {@code customer}.
     */
    @GetMapping
    public PagedModel<HistoryResponse> findAll(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long mechanicId,
            @RequestParam(required = false) Long makeId,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(this.historyService.findAll(from, to, mechanicId, makeId, search, pageable));
    }
}
