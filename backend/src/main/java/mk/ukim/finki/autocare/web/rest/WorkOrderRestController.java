package mk.ukim.finki.autocare.web.rest;

import jakarta.validation.Valid;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.dto.StatusChangeDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderStatusResponse;
import mk.ukim.finki.autocare.service.WorkOrderStatusService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Work orders, for the admin and for mechanics. Which work orders a mechanic may change, and how, is checked in the
 * service: only their own.
 */
@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderRestController {

    private final WorkOrderStatusService workOrderStatusService;

    public WorkOrderRestController(WorkOrderStatusService workOrderStatusService) {
        this.workOrderStatusService = workOrderStatusService;
    }

    /**
     * {@code POST /api/work-orders/{id}/status} with {@code {"fromStatus": "OPEN", "status": "IN_PROGRESS"}}: every
     * status move goes through here. {@code fromStatus} is the status the screen was showing; the move is refused
     * when the work order has another one by now.
     */
    @PostMapping("/{id}/status")
    public WorkOrderStatusResponse changeStatus(@PathVariable Long id, @AuthenticationPrincipal User user,
                                                @Valid @RequestBody StatusChangeDto dto) {
        return this.workOrderStatusService.changeStatus(id, user.getId(), dto);
    }
}
