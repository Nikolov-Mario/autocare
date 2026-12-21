package mk.ukim.finki.autocare.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.hibernate.annotations.ColumnDefault;

import java.time.Instant;
import java.time.LocalDateTime;

/**
 * One visit of a vehicle to the shop, from the booking to the finished work. A booking and its job are this same
 * record in two stages; a walk-in starts directly in the shop and has no booking time.
 * <p>
 * A vehicle's service history is its completed work orders, so nothing is copied anywhere on completion.
 * The parts used are its {@link PartLine}s, and every status it has been in is a {@link WorkOrderStatusChange}.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "work_orders")
public class WorkOrder extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    /** The customer the work is done for. It stays the same when the vehicle later changes owner. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    /** Whoever does the work, a mechanic or the admin; empty while unassigned. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mechanic_id")
    private User mechanic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkOrderStatus status;

    /** Why the car comes in, for example "Чука напред лево при кочење". */
    @Column(nullable = false, length = 500)
    private String reason;

    /** When a booked car is dropped off, by the shop's clock; empty for a walk-in. */
    private LocalDateTime scheduledAt;

    /** The odometer reading in km when the car came in; empty until someone enters it. */
    private Integer mileageAtIntake;

    /** What was done on the car. Optional until the work order is completed. */
    @Column(length = 2000)
    private String workDone;

    @Column(length = 2000)
    private String internalNotes;

    /** When the work was first completed. Reopening and completing it again doesn't change this. */
    private Instant completedAt;

    /**
     * How many times the work done, parts, mileage or notes have been changed. A form that was loaded before the
     * last change is recognised by it. Status moves and a change of mechanic don't count.
     */
    @ColumnDefault("0")
    @Column(nullable = false)
    private int editVersion;

    public WorkOrder(Vehicle vehicle, Customer customer, WorkOrderStatus status, String reason) {
        this.vehicle = vehicle;
        this.customer = customer;
        this.status = status;
        this.reason = reason;
    }

    public boolean isAssignedTo(User user) {
        return this.mechanic != null && this.mechanic.getId().equals(user.getId());
    }
}
