package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.repository.MakeRepository.MakeUsage;

/**
 * A make from the catalog.
 *
 * @param vehicleCount how many vehicles use it, deactivated ones included; only a make with none can be deleted
 */
public record MakeResponse(
        Long id,
        String name,
        long vehicleCount
) {

    public static MakeResponse from(Make make, long vehicleCount) {
        return new MakeResponse(make.getId(), make.getName(), vehicleCount);
    }

    public static MakeResponse from(MakeUsage usage) {
        return new MakeResponse(usage.getId(), usage.getName(), usage.getVehicleCount());
    }
}
