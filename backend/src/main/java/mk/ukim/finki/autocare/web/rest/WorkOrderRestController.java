package mk.ukim.finki.autocare.web.rest;

import jakarta.validation.Valid;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.dto.BookingDto;
import mk.ukim.finki.autocare.model.dto.BookingResponse;
import mk.ukim.finki.autocare.model.dto.MechanicChangeDto;
import mk.ukim.finki.autocare.model.dto.MyWorkOrderCardResponse;
import mk.ukim.finki.autocare.model.dto.NewBookingDto;
import mk.ukim.finki.autocare.model.dto.NewWalkInDto;
import mk.ukim.finki.autocare.model.dto.StatusChangeDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderCardResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderCreatedResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDetailResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderStatusResponse;
import mk.ukim.finki.autocare.service.WorkOrderService;
import mk.ukim.finki.autocare.service.WorkOrderStatusService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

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
     * {@code GET /api/work-orders/board?mechanicId=2&search=sk1234}: the cards of the admin's board, the newest arrival
     * first, all of them at once. Admin only. {@code unassigned=true} instead of {@code mechanicId} gives the ones
     * without a mechanic. The search matches part of the plate, spaces and dashes ignored.
     */
    @GetMapping("/board")
    @PreAuthorize("hasRole('ADMIN')")
    public List<WorkOrderCardResponse> findBoard(@RequestParam(required = false) Long mechanicId,
                                                 @RequestParam(defaultValue = "false") boolean unassigned,
                                                 @RequestParam(required = false) String search) {
        return this.workOrderService.findBoard(mechanicId, unassigned, search);
    }

    /**
     * {@code GET /api/work-orders/mine}: the cards of the logged-in user's own board, with the customer's name and
     * phone. Their bookings come first, the earliest on top, and then the cars in the shop, the newest arrival first.
     */
    @GetMapping("/mine")
    public List<MyWorkOrderCardResponse> findMine(@AuthenticationPrincipal User user) {
        return this.workOrderService.findMine(user.getId());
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
     * {@code GET /api/work-orders/bookings?week=2026-12-24}: the week calendar, everything booked for the week of that
     * day, Monday to Sunday, whatever its status is now. Admin only. The earliest is first, all of them at once.
     */
    @GetMapping("/bookings")
    @PreAuthorize("hasRole('ADMIN')")
    public List<BookingResponse> findBookings(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week) {
        return this.workOrderService.findBookings(week);
    }

    /**
     * {@code POST /api/work-orders/bookings/add} with {@code {"vehicleId": 1, "scheduledAt": "2026-12-28T09:00",
     * "reason": "Чука напред лево", "mechanicId": 2}}: a booking. Admin only. The time is the one on the shop's clock,
     * and the mechanic is optional.
     */
    @PostMapping("/bookings/add")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkOrderCreatedResponse addBooking(@AuthenticationPrincipal User user,
                                               @Valid @RequestBody NewBookingDto dto) {
        return this.workOrderService.addBooking(user.getId(), dto);
    }

    /**
     * {@code PUT /api/work-orders/bookings/edit/{id}} with {@code {"scheduledAt": "2026-12-28T09:00",
     * "reason": "Чука напред лево"}}: moves a booking or corrects its reason, until the car comes. Admin only. The
     * mechanic is changed with {@link #assign}.
     */
    @PutMapping("/bookings/edit/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public WorkOrderDetailResponse editBooking(@PathVariable Long id, @Valid @RequestBody BookingDto dto) {
        return this.workOrderService.editBooking(id, dto);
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
