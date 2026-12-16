package mk.ukim.finki.autocare.web.rest;

import jakarta.validation.Valid;
import mk.ukim.finki.autocare.model.dto.MakeDto;
import mk.ukim.finki.autocare.model.dto.MakeResponse;
import mk.ukim.finki.autocare.service.MakeService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The car make catalog: every logged-in user reads it; only the admin adds, renames and deletes makes. */
@RestController
@RequestMapping("/api/makes")
public class MakeRestController {

    private final MakeService makeService;

    public MakeRestController(MakeService makeService) {
        this.makeService = makeService;
    }

    /** {@code GET /api/makes}: every make sorted by name, with its vehicle count. One list, not paginated. */
    @GetMapping
    public List<MakeResponse> findAll() {
        return this.makeService.findAll();
    }

    @PostMapping("/add")
    @PreAuthorize("hasRole('ADMIN')")
    public MakeResponse add(@Valid @RequestBody MakeDto dto) {
        return this.makeService.add(dto);
    }

    @PutMapping("/edit/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public MakeResponse edit(@PathVariable Long id, @Valid @RequestBody MakeDto dto) {
        return this.makeService.edit(id, dto);
    }

    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        this.makeService.delete(id);
    }
}
