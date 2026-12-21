package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.PartLine;

import java.math.BigDecimal;

/**
 * One part used on a work order.
 *
 * @param id sent back when the form is saved, so the part is kept rather than entered again
 */
public record PartLineResponse(
        Long id,
        String name,
        BigDecimal quantity
) {
    public static PartLineResponse from(PartLine part) {
        return new PartLineResponse(part.getId(), part.getName(), part.getQuantity());
    }
}
