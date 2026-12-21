package mk.ukim.finki.autocare.web.rest;

import jakarta.validation.Valid;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.dto.MechanicChangeDto;
import mk.ukim.finki.autocare.model.dto.NewWalkInDto;
import mk.ukim.finki.autocare.model.dto.StatusChangeDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderCreatedResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDetailResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderStatusResponse;
import mk.ukim.finki.autocare.service.WorkOrderService;
import mk.ukim.finki.autocare.service.WorkOrderStatusService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Work orders, for the admin and for mechanics. Which work orders a mechanic may open and change, and how, is checked
 * in the service: only their own. An admin-only address has its own {@code @PreAuthorize} and its own URL rule in
 * {@code WebSecurityConfig}.
 */
@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderRestController {

    private final WorkOrderService workOrderService;
    private final WorkOrderStatusService workOrderStatusService;

    public WorkOrderRestController(WorkOrderService workOrderService, WorkOrderStatusService workOrderStatusService) {
        this.workOrderService = workOrderService;
        this.workOrderStatusService = workOrderStatusService;
    }

    /**
     * {@code POST /api/work-orders/add} with {@code {"vehicleId": 1, "reason": "Чука напред лево", "mechanicId": 2}}:
     * a walk-in, a car that came in without a booking. Admin only. The mechanic is optional.
     */
    @PostMapping("/add")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkOrderCreatedResponse add(@AuthenticationPrincipal User user, @Valid @RequestBody NewWalkInDto dto) {
        return this.workOrderService.addWalkIn(user.getId(), dto);
    }

    /**
     * {@code GET /api/work-orders/{id}}: everything the work order's page shows, with its parts and status log. A
     * mechanic gets 403 for a work order that isn't assigned to them.
     */
    @GetMapping("/{id}")
    public WorkOrderDetailResponse findById(@PathVariable Long id, @AuthenticationPrincipal User user) {
        return this.workOrderService.findById(id, user.getId());
    }

    /**
     * {@code PUT /api/work-orders/edit/{id}} with {@code {"editVersion": 3, "mileageAtIntake": 152300,
     * "workDone": "Сменети плочки", "internalNotes": null, "parts": [{"id": 7, "name": "Плочки", "quantity": 4}]}}:
     * the whole form at once. {@code editVersion} is the number the form was loaded with; the save is refused when
     * someone has changed these fields since. A new part has no {@code id}, and a saved one that isn't sent is removed.
     */
    @PutMapping("/edit/{id}")
    public WorkOrderDetailResponse edit(@PathVariable Long id, @AuthenticationPrincipal User user,
                                        @Valid @RequestBody WorkOrderDto dto) {
        return this.workOrderService.edit(id, user.getId(), dto);
    }

    /**
     * {@code POST /api/work-orders/{id}/assign} with {@code {"mechanicId": 2}}: an active mechanic or the admin does
     * the work from now on; without a {@code mechanicId}, nobody is assigned. Admin only.
     */
    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkOrderDetailResponse assign(@PathVariable Long id, @Valid @RequestBody MechanicChangeDto dto) {
        return this.workOrderService.assign(id, dto);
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
