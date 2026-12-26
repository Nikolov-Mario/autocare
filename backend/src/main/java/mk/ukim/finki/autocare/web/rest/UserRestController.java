package mk.ukim.finki.autocare.web.rest;

import jakarta.validation.Valid;
import mk.ukim.finki.autocare.model.dto.MechanicResponse;
import mk.ukim.finki.autocare.model.dto.NewMechanicDto;
import mk.ukim.finki.autocare.model.dto.NewPasswordDto;
import mk.ukim.finki.autocare.model.dto.StaffResponse;
import mk.ukim.finki.autocare.model.dto.UserDto;
import mk.ukim.finki.autocare.model.dto.UserResponse;
import mk.ukim.finki.autocare.service.UserService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The users screen: the admin manages the mechanics' accounts. Admin only. */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserRestController {

    private final UserService userService;

    public UserRestController(UserService userService) {
        this.userService = userService;
    }

    /** {@code GET /api/users?page=0&search=петров}: 20 per page, the admin first, then by name. */
    @GetMapping
    public PagedModel<UserResponse> findAll(@RequestParam(required = false) String search,
                                            @PageableDefault(size = 20) Pageable pageable) {
        return new PagedModel<>(this.userService.findAll(search, pageable));
    }

    /**
     * {@code GET /api/users/assignable}: everyone a work order can be assigned to, the active mechanics and the admin,
     * for the mechanic picker. One list, the admin first, then by name.
     */
    @GetMapping("/assignable")
    public List<MechanicResponse> findAssignable() {
        return this.userService.findAssignable();
    }

    /**
     * {@code GET /api/users/staff}: everyone with an account, for the service history's mechanic filter. One list, the
     * admin first, then the active mechanics by name, then the deactivated ones.
     */
    @GetMapping("/staff")
    public List<StaffResponse> findStaff() {
        return this.userService.findStaff();
    }

    @PostMapping("/add")
    public UserResponse add(@Valid @RequestBody NewMechanicDto dto) {
        return this.userService.addMechanic(dto);
    }

    @PutMapping("/edit/{id}")
    public UserResponse edit(@PathVariable Long id, @Valid @RequestBody UserDto dto) {
        return this.userService.edit(id, dto);
    }

    @PostMapping("/{id}/password")
    public void resetPassword(@PathVariable Long id, @Valid @RequestBody NewPasswordDto dto) {
        this.userService.resetPassword(id, dto);
    }

    @PostMapping("/{id}/deactivate")
    public UserResponse deactivate(@PathVariable Long id) {
        return this.userService.deactivate(id);
    }

    @PostMapping("/{id}/reactivate")
    public UserResponse reactivate(@PathVariable Long id) {
        return this.userService.reactivate(id);
    }
}
