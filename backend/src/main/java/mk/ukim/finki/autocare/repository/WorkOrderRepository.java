package mk.ukim.finki.autocare.repository;

import jakarta.persistence.LockModeType;
import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long>, JpaSpecificationExecutor<WorkOrder> {

    /**
     * The work order, locked until the transaction ends. Anyone else who wants to change it waits here and then
     * reads it as it has become, so two changes at the same moment are made one after the other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WorkOrder w where w.id = :id")
    Optional<WorkOrder> findByIdForUpdate(Long id);

    /**
     * When the vehicle came in for each of its work orders in one of these statuses, the last arrival first. That's
     * the status log's one line to {@code OPEN}, which every work order in the shop has; it comes with its work order.
     */
    @Query("""
            select arrival from WorkOrderStatusChange arrival
            join fetch arrival.workOrder w join fetch w.vehicle
            where arrival.toStatus = OPEN and w.vehicle = :vehicle and w.status in :statuses
            order by arrival.changedAt desc, w.id desc""")
    List<WorkOrderStatusChange> findArrivalsByVehicle(Vehicle vehicle, Collection<WorkOrderStatus> statuses);

    /**
     * The same for the work orders that are done for this customer, each with its vehicle, which may have another
     * owner by now.
     */
    @Query("""
            select arrival from WorkOrderStatusChange arrival
            join fetch arrival.workOrder w join fetch w.vehicle
            where arrival.toStatus = OPEN and w.customer = :customer and w.status in :statuses
            order by arrival.changedAt desc, w.id desc""")
    List<WorkOrderStatusChange> findArrivalsByCustomer(Customer customer, Collection<WorkOrderStatus> statuses);

    /**
     * The vehicle's open bookings, the earliest first. One whose time has passed is there too, until it's marked as
     * arrived, cancelled or a no-show.
     */
    @Query("""
            select w from WorkOrder w
            where w.status = BOOKED and w.vehicle = :vehicle
            order by w.scheduledAt, w.id""")
    List<WorkOrder> findOpenBookingsByVehicle(Vehicle vehicle);

    /** The same for the bookings made for this customer, each with its vehicle. */
    @EntityGraph(attributePaths = "vehicle")
    @Query("""
            select w from WorkOrder w
            where w.status = BOOKED and w.customer = :customer
            order by w.scheduledAt, w.id""")
    List<WorkOrder> findOpenBookingsByCustomer(Customer customer);

    /**
     * The mechanic's work orders in one of these statuses that have never been completed, locked until the transaction
     * ends. One that someone is completing at the same moment is waited for, and then left out.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select w from WorkOrder w
            where w.mechanic = :mechanic and w.status in :statuses and w.completedAt is null
            order by w.id""")
    List<WorkOrder> findNeverCompletedForUpdate(User mechanic, Collection<WorkOrderStatus> statuses);

    /** The vehicle's work order with this status and booking time, if it has one, for example its open booking. */
    Optional<WorkOrder> findFirstByVehicleAndStatusAndScheduledAt(Vehicle vehicle, WorkOrderStatus status,
                                                                  LocalDateTime scheduledAt);

    /** How many work orders the vehicle has, whatever their status. */
    long countByVehicle(Vehicle vehicle);

    /** How many work orders are or were done for this customer, whatever their status. */
    long countByCustomer(Customer customer);

    /** How many work orders each of these vehicles has, whatever their status. Vehicles with none are left out. */
    @Query("""
            select w.vehicle.id as recordId, count(w) as workOrderCount
            from WorkOrder w
            where w.vehicle.id in :vehicleIds
            group by w.vehicle.id""")
    List<WorkOrderCount> countByVehicleIds(Collection<Long> vehicleIds);

    /** How many work orders each of these customers has, whatever their status. Customers with none are left out. */
    @Query("""
            select w.customer.id as recordId, count(w) as workOrderCount
            from WorkOrder w
            where w.customer.id in :customerIds
            group by w.customer.id""")
    List<WorkOrderCount> countByCustomerIds(Collection<Long> customerIds);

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

    /**
     * The work orders on the boards, each with its vehicle, customer and mechanic: the ones in the shop, and the ones
     * completed today. The car that came in last is first; it came in at the status log's one line to {@code OPEN}.
     * <p>
     * "Completed today" also comes from the status log. The completion time can't tell, because an old work order that
     * is reopened and completed again keeps its first one.
     *
     * @param inShop       the statuses of the work orders in the shop
     * @param startOfToday when today began in the shop's time zone
     * @param mechanicId   only this person's work orders, or {@code null} for everyone's
     * @param unassigned   {@code true}: only the work orders without a mechanic
     * @param platePattern a LIKE pattern with {@code !} as the escape character, matched against the plate key, for
     *                     example {@code "%SK1234%"}; {@code "%%"} matches every plate
     */
    @EntityGraph(attributePaths = {"vehicle.make", "customer", "mechanic"})
    @Query("""
            select w from WorkOrder w
            join WorkOrderStatusChange arrival on arrival.workOrder = w and arrival.toStatus = OPEN
            where (w.status in :inShop
                or (w.status = COMPLETED and exists (
                    select 1 from WorkOrderStatusChange completion
                    where completion.workOrder = w
                      and completion.toStatus = COMPLETED
                      and completion.changedAt >= :startOfToday)))
              and (:mechanicId is null or w.mechanic.id = :mechanicId)
              and (:unassigned = false or w.mechanic is null)
              and w.vehicle.plateKey like :platePattern escape '!'
            order by arrival.changedAt desc, w.id desc""")
    List<WorkOrder> findOnBoard(Collection<WorkOrderStatus> inShop, Instant startOfToday, Long mechanicId,
                                boolean unassigned, String platePattern);

    /**
     * The bookings assigned to this person whose car hasn't come yet, each with its vehicle and customer. One whose
     * time has passed is there too, until it's marked as arrived, cancelled or a no-show. The earliest is first, and of
     * two at the same time the one that was booked first.
     */
    @EntityGraph(attributePaths = {"vehicle.make", "customer"})
    @Query("""
            select w from WorkOrder w
            where w.status = BOOKED and w.mechanic.id = :mechanicId
            order by w.scheduledAt, w.id""")
    List<WorkOrder> findOpenBookings(Long mechanicId);

    /**
     * The work orders that were booked for a time from {@code from} until just before {@code until}, whatever their
     * status is now, each with its vehicle, customer and mechanic. The earliest is first, and of two at the same time
     * the one that was booked first. A walk-in has no booking time, so it's never one of them.
     */
    @EntityGraph(attributePaths = {"vehicle.make", "customer", "mechanic"})
    @Query("""
            select w from WorkOrder w
            where w.scheduledAt >= :from and w.scheduledAt < :until
            order by w.scheduledAt, w.id""")
    List<WorkOrder> findBookedFor(LocalDateTime from, LocalDateTime until);

    /**
     * The bookings for a time before this one whose car hasn't come and that nobody has marked as cancelled or a
     * no-show, each with its vehicle, customer and mechanic, in the same order as {@link #findBookedFor}.
     */
    @EntityGraph(attributePaths = {"vehicle.make", "customer", "mechanic"})
    @Query("""
            select w from WorkOrder w
            where w.status = BOOKED and w.scheduledAt < :time
            order by w.scheduledAt, w.id""")
    List<WorkOrder> findOpenBookingsBefore(LocalDateTime time);

    /** The vehicle's completed work orders, each with its customer and mechanic. The page gives the order. */
    @EntityGraph(attributePaths = {"customer", "mechanic"})
    @Query("select w from WorkOrder w where w.vehicle = :vehicle and w.status = COMPLETED")
    Page<WorkOrder> findCompletedByVehicle(Vehicle vehicle, Pageable pageable);

    /**
     * The work orders that meet these conditions, each with its vehicle, customer and mechanic. The page gives the
     * order.
     */
    @Override
    @EntityGraph(attributePaths = {"vehicle.make", "customer", "mechanic"})
    Page<WorkOrder> findAll(Specification<WorkOrder> conditions, Pageable pageable);

    /** How many work orders have each of these statuses. A status that none has is left out. */
    @Query("""
            select w.status as status, count(w) as workOrderCount,
                   sum(case when w.mechanic is null then 1 else 0 end) as unassignedCount
            from WorkOrder w
            where w.status in :statuses
            group by w.status""")
    List<StatusCount> countByStatuses(Collection<WorkOrderStatus> statuses);

    /** One row of {@link #countByVehicleIds} or {@link #countByCustomerIds}. */
    interface WorkOrderCount {

        /** The vehicle's or the customer's id. */
        Long getRecordId();

        long getWorkOrderCount();
    }

    /** One row of {@link #countByStatuses}. */
    interface StatusCount {

        WorkOrderStatus getStatus();

        long getWorkOrderCount();

        /** How many of them have no mechanic. */
        long getUnassignedCount();
    }
}
