package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Vehicle;

import java.util.Map;

/** What a duplicate plate or VIN error says about the vehicle that already has it. */
final class DuplicateVehicles {

    private DuplicateVehicles() {
    }

    /**
     * "Возилото SK 1234 AB (Volkswagen Golf, Ана Петровска) веќе ја има оваа табличка.", or for an inactive
     * vehicle "Неактивното возило … Можете повторно да го активирате."
     *
     * @param hasIt the end of the sentence, for example "веќе ја има оваа табличка"
     */
    static String message(Vehicle existing, String hasIt) {
        Customer owner = existing.getOwner();
        String vehicle = "%s (%s %s, %s %s)".formatted(existing.getPlate(), existing.getMake().getName(),
                existing.getModel(), owner.getFirstName(), owner.getLastName());
        return existing.isActive()
                ? "Возилото %s %s.".formatted(vehicle, hasIt)
                : "Неактивното возило %s %s. Можете повторно да го активирате.".formatted(vehicle, hasIt);
    }

    /** The existing vehicle's id, plate and whether it's inactive, so the form can link to it or reactivate it. */
    static Map<String, Object> details(Vehicle existing) {
        return Map.of("vehicleId", existing.getId(), "plate", existing.getPlate(), "inactive", !existing.isActive());
    }
}
