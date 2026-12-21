package mk.ukim.finki.autocare.repository;

import jakarta.persistence.LockModeType;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;

@Repository
public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {

    /**
     * The work order, locked until the transaction ends. Anyone else who wants to change it waits here and then
     * reads it as it has become, so two changes at the same moment are made one after the other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WorkOrder w where w.id = :id")
    Optional<WorkOrder> findByIdForUpdate(Long id);

    /** The vehicle's newest work order in one of these statuses. */
    Optional<WorkOrder> findFirstByVehicleAndStatusInOrderByIdDesc(Vehicle vehicle,
                                                                   Collection<WorkOrderStatus> statuses);

    /**
     * The mileage of the vehicle's most recent visit before this one, among the visits that have a mileage. A visit
     * starts when the car comes in, which is the status log's one line to {@code OPEN}. That's also right for an old
     * work order that was reopened, and for a booking made long before the car came. Cancelled visits don't count:
     * one may have been entered on the wrong car.
     */
    @Query("""
            select earlier.mileageAtIntake
            from WorkOrderStatusChange thisArrival, WorkOrderStatusChange arrival join arrival.workOrder earlier
            where thisArrival.workOrder = :workOrder
              and thisArrival.toStatus = OPEN
              and earlier.vehicle = thisArrival.workOrder.vehicle
              and arrival.toStatus = OPEN
              and arrival.changedAt < thisArrival.changedAt
              and earlier.mileageAtIntake is not null
              and earlier.status <> CANCELLED
            order by arrival.changedAt desc, earlier.id desc
            limit 1""")
    Optional<Integer> findLastRecordedMileage(WorkOrder workOrder);
}
