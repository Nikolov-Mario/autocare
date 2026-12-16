package mk.ukim.finki.autocare.web.rest;

import jakarta.validation.Valid;
import mk.ukim.finki.autocare.model.dto.CustomerDetailResponse;
import mk.ukim.finki.autocare.model.dto.CustomerDto;
import mk.ukim.finki.autocare.model.dto.CustomerResponse;
import mk.ukim.finki.autocare.service.CustomerService;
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

/** The customers screen: the admin keeps the shop's customer records. Admin only. */
@RestController
@RequestMapping("/api/customers")
@PreAuthorize("hasRole('ADMIN')")
public class CustomerRestController {

    private final CustomerService customerService;

    public CustomerRestController(CustomerService customerService) {
        this.customerService = customerService;
    }

    /**
     * {@code GET /api/customers?page=0&search=петровска&includeInactive=true&sort=phone,desc}: 20 per page,
     * active customers only unless {@code includeInactive=true}; sorted by last name, then first name, unless
     * {@code sort} names {@code lastName}, {@code firstName}, {@code phone} or {@code email}.
     */
    @GetMapping
    public PagedModel<CustomerResponse> findAll(@RequestParam(required = false) String search,
                                                @RequestParam(defaultValue = "false") boolean includeInactive,
                                                @PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(this.customerService.findAll(search, includeInactive, pageable));
    }

    @GetMapping("/{id}")
    public CustomerDetailResponse findById(@PathVariable Long id) {
        return this.customerService.findById(id);
    }

    @PostMapping("/add")
    public CustomerResponse add(@Valid @RequestBody CustomerDto dto) {
        return this.customerService.add(dto);
    }

    @PutMapping("/edit/{id}")
    public CustomerResponse edit(@PathVariable Long id, @Valid @RequestBody CustomerDto dto) {
        return this.customerService.edit(id, dto);
    }

    @DeleteMapping("/delete/{id}")
    public void delete(@PathVariable Long id) {
        this.customerService.delete(id);
    }

    @PostMapping("/{id}/deactivate")
    public CustomerResponse deactivate(@PathVariable Long id) {
        return this.customerService.deactivate(id);
    }

    @PostMapping("/{id}/reactivate")
    public CustomerResponse reactivate(@PathVariable Long id) {
        return this.customerService.reactivate(id);
    }
}
