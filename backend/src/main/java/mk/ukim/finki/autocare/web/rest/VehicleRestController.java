package mk.ukim.finki.autocare.web.rest;

import jakarta.validation.Valid;
import mk.ukim.finki.autocare.model.dto.NewVehicleDto;
import mk.ukim.finki.autocare.model.dto.OwnerChangeDto;
import mk.ukim.finki.autocare.model.dto.VehicleChoiceResponse;
import mk.ukim.finki.autocare.model.dto.VehicleDto;
import mk.ukim.finki.autocare.model.dto.VehicleLookupResponse;
import mk.ukim.finki.autocare.model.dto.VehicleResponse;
import mk.ukim.finki.autocare.service.VehicleService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The admin's vehicles screen: the shop's vehicles with their owners. Admin only; every response here carries
 * owner fields, so none of it is for mechanics. The one exception is the plate lookup, which has no owner fields:
 * its own {@code @PreAuthorize} replaces the class's, and its own URL rule in {@code WebSecurityConfig} comes
 * before the admin-only one.
 */
@RestController
@RequestMapping("/api/vehicles")
@PreAuthorize("hasRole('ADMIN')")
public class VehicleRestController {

    private final VehicleService vehicleService;

    public VehicleRestController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    /**
     * {@code GET /api/vehicles?page=0&search=sk1234&includeInactive=true&sort=year,desc}: 20 per page,
     * active vehicles only unless {@code includeInactive=true}; sorted by plate unless {@code sort} names
     * {@code plate}, {@code make}, {@code model}, {@code year} or {@code owner}. The search matches part of the
     * plate (spaces and dashes ignored) or part of the owner's name.
     */
    @GetMapping
    public PagedModel<VehicleResponse> findAll(@RequestParam(required = false) String search,
                                               @RequestParam(defaultValue = "false") boolean includeInactive,
                                               @PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(this.vehicleService.findAll(search, includeInactive, pageable));
    }

    /**
     * {@code GET /api/vehicles/lookup?plate=sk1234&includeInactive=true&page=0}: the plate lookup, the one address
     * here that mechanics may use. No owner fields and no notes. 20 per page, always sorted by plate; any
     * {@code sort} is refused. Active vehicles only unless {@code includeInactive=true}. An empty {@code plate}
     * gives an empty page.
     */
    @GetMapping("/lookup")
    @PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
    public PagedModel<VehicleLookupResponse> lookup(@RequestParam(required = false) String plate,
                                                    @RequestParam(defaultValue = "false") boolean includeInactive,
                                                    @PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(this.vehicleService.lookup(plate, includeInactive, pageable));
    }

    /**
     * {@code GET /api/vehicles/for-work-order?search=sk1234&page=0}: the vehicles a work order can be opened for,
     * active ones with an active owner. A car that's already in the shop is there too, marked. The search is the same
     * as in the vehicles list. 20 per page, always sorted by plate; any {@code sort} is refused.
     */
    @GetMapping("/for-work-order")
    public PagedModel<VehicleChoiceResponse> findForWorkOrder(@RequestParam(required = false) String search,
                                                              @PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(this.vehicleService.findForWorkOrder(search, pageable));
    }

    @GetMapping("/{id}")
    public VehicleResponse findById(@PathVariable Long id) {
        return this.vehicleService.findById(id);
    }

    @PostMapping("/add")
    public VehicleResponse add(@Valid @RequestBody NewVehicleDto dto) {
        return this.vehicleService.add(dto);
    }

    @PutMapping("/edit/{id}")
    public VehicleResponse edit(@PathVariable Long id, @Valid @RequestBody VehicleDto dto) {
        return this.vehicleService.edit(id, dto);
    }

    /** {@code POST /api/vehicles/{id}/change-owner} with {@code {"ownerId": 12}}: an active customer. */
    @PostMapping("/{id}/change-owner")
    public VehicleResponse changeOwner(@PathVariable Long id, @Valid @RequestBody OwnerChangeDto dto) {
        return this.vehicleService.changeOwner(id, dto);
    }

    @DeleteMapping("/delete/{id}")
    public void delete(@PathVariable Long id) {
        this.vehicleService.delete(id);
    }

    @PostMapping("/{id}/deactivate")
    public VehicleResponse deactivate(@PathVariable Long id) {
        return this.vehicleService.deactivate(id);
    }

    @PostMapping("/{id}/reactivate")
    public VehicleResponse reactivate(@PathVariable Long id) {
        return this.vehicleService.reactivate(id);
    }
}
