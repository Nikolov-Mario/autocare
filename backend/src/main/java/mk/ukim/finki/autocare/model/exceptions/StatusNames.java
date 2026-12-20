package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

/** The Macedonian names of the work order statuses, as the screens show them, for the error messages. */
final class StatusNames {

    private StatusNames() {
    }

    static String of(WorkOrderStatus status) {
        return switch (status) {
            case BOOKED -> "Закажан";
            case OPEN -> "Отворен";
            case IN_PROGRESS -> "Во тек";
            case WAITING_FOR_PARTS -> "Чека делови";
            case COMPLETED -> "Завршен";
            case CANCELLED -> "Откажан";
            case NO_SHOW -> "Не се појави";
        };
    }
}
