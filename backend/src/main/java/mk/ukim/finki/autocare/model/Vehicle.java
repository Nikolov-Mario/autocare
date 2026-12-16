package mk.ukim.finki.autocare.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mk.ukim.finki.autocare.model.enumerations.FuelType;

/**
 * A customer's vehicle. It has exactly one current owner, who can change; its service history stays with it.
 * <p>
 * The plate is stored in upper case as entered, for example "SK 1234 AB". The plate key is the same plate
 * without spaces and dashes ("SK1234AB"): plates are compared by it, and no two vehicles share it,
 * deactivated ones included. The VIN is optional; an empty one is stored as {@code NULL}, so any number of
 * vehicles can have none, while an entered VIN is unique.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "vehicles", uniqueConstraints = {
        @UniqueConstraint(name = "uk_vehicles_plate_key", columnNames = "plate_key"),
        @UniqueConstraint(name = "uk_vehicles_vin", columnNames = "vin")})
public class Vehicle extends BaseEntity {

    /** Upper case, spaces and dashes as entered, for example "SK 1234 AB". */
    @Column(nullable = false)
    private String plate;

    /** The plate without spaces and dashes, for example "SK1234AB". */
    @Column(nullable = false)
    private String plateKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "make_id", nullable = false)
    private Make make;

    /** Free text, for example "Golf". */
    @Column(nullable = false)
    private String model;

    @Column(nullable = false)
    private int year;

    /** Upper case; {@code NULL} when not entered. */
    private String vin;

    @Enumerated(EnumType.STRING)
    private FuelType fuelType;

    @Column(length = 2000)
    private String notes;

    @Column(nullable = false)
    private boolean active = true;

    /** The current owner. Each work order keeps the customer it was done for, so this can change. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private Customer owner;

    public Vehicle(String plate, String plateKey, Make make, String model, int year, Customer owner) {
        this.plate = plate;
        this.plateKey = plateKey;
        this.make = make;
        this.model = model;
        this.year = year;
        this.owner = owner;
    }
}
