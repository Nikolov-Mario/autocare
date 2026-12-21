package mk.ukim.finki.autocare.model.dto;

/**
 * Who does the work from now on.
 *
 * @param mechanicId an active mechanic or the admin; empty for nobody, so the work order is unassigned
 */
public record MechanicChangeDto(
        Long mechanicId
) {
}
