package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.MakeDto;
import mk.ukim.finki.autocare.model.dto.MakeResponse;

import java.util.List;

/**
 * The car make catalog. Names are trimmed, runs of spaces become one, and no two makes have the same name
 * ignoring upper/lower case.
 */
public interface MakeService {

    /** Every make, sorted by name, each with how many vehicles use it. One list, not paginated. */
    List<MakeResponse> findAll();

    MakeResponse add(MakeDto dto);

    /** Renames a make. A make may be renamed to its own name in another case, for example "Bmw" to "BMW". */
    MakeResponse edit(Long id, MakeDto dto);

    /** Deletes a make that no vehicle uses, deactivated vehicles included. */
    void delete(Long id);
}
