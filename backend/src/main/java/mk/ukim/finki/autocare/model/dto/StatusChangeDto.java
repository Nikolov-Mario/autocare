package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotNull;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

/**
 * A status move as the user's screen asks for it.
 *
 * @param fromStatus the status the screen was showing. If the work order has another one by now, the move is
 *                   refused, so an outdated screen can't make a move its user didn't mean.
 * @param status     the status to move it to
 */
public record StatusChangeDto(
        @NotNull(message = "Недостасува статусот од кој се менува.")
        WorkOrderStatus fromStatus,

        @NotNull(message = "Изберете статус.")
        WorkOrderStatus status
) {
}
