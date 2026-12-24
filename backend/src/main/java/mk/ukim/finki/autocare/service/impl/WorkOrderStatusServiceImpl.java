package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.dto.StatusChangeDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderStatusResponse;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.model.exceptions.CustomerInactiveException;
import mk.ukim.finki.autocare.model.exceptions.CustomerNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.MechanicRequiredException;
import mk.ukim.finki.autocare.model.exceptions.NoShowTooEarlyException;
import mk.ukim.finki.autocare.model.exceptions.StatusMoveAdminOnlyException;
import mk.ukim.finki.autocare.model.exceptions.StatusMoveNotAllowedException;
import mk.ukim.finki.autocare.model.exceptions.UserNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.VehicleAlreadyInShopException;
import mk.ukim.finki.autocare.model.exceptions.VehicleInactiveException;
import mk.ukim.finki.autocare.model.exceptions.VehicleNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.WorkDoneRequiredException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderNotAssignedToYouException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderStatusChangedException;
import mk.ukim.finki.autocare.repository.CustomerRepository;
import mk.ukim.finki.autocare.repository.UserRepository;
import mk.ukim.finki.autocare.repository.VehicleRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.repository.WorkOrderStatusChangeRepository;
import mk.ukim.finki.autocare.service.WorkOrderStatusService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;

@Service
public class WorkOrderStatusServiceImpl implements WorkOrderStatusService {

    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderStatusChangeRepository statusChangeRepository;
    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;
    private final Clock clock;

    public WorkOrderStatusServiceImpl(WorkOrderRepository workOrderRepository,
                                      WorkOrderStatusChangeRepository statusChangeRepository,
                                      UserRepository userRepository, VehicleRepository vehicleRepository,
                                      CustomerRepository customerRepository, Clock clock) {
        this.workOrderRepository = workOrderRepository;
        this.statusChangeRepository = statusChangeRepository;
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
        this.clock = clock;
    }

    /**
     * Whose work order it is comes first, so a mechanic learns nothing about someone else's, not even its status.
     * The outdated screen comes before the move itself: the admin's "parts arrived" on a work order that has been
     * completed since would otherwise reopen it.
     */
    @Override
    @Transactional
    public WorkOrderStatusResponse changeStatus(Long id, Long userId, StatusChangeDto dto) {
        User user = this.userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        WorkOrder workOrder = this.workOrderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new WorkOrderNotFoundException(id));

        if (!user.isAdmin() && !workOrder.isAssignedTo(user)) {
            throw new WorkOrderNotAssignedToYouException();
        }
        if (workOrder.getStatus() != dto.fromStatus()) {
            throw new WorkOrderStatusChangedException(workOrder);
        }
        StatusMove move = StatusMove.between(dto.fromStatus(), dto.status())
                .orElseThrow(() -> new StatusMoveNotAllowedException(dto.fromStatus(), dto.status()));
        if (move.isAdminOnly() && !user.isAdmin()) {
            throw new StatusMoveAdminOnlyException(dto.fromStatus(), dto.status());
        }

        Instant now = Instant.now(this.clock);
        switch (move) {
            case COMPLETE -> complete(workOrder, now);
            case REOPEN -> lockActiveVehicleAndCustomer(workOrder);
            case ARRIVE -> checkCanArrive(workOrder);
            case MARK_NO_SHOW -> checkDropOffTimeHasCome(workOrder, now);
            default -> {
                // The other moves change only the status.
            }
        }
        workOrder.setStatus(dto.status());
        log(workOrder, dto.fromStatus(), user, now);
        return WorkOrderStatusResponse.from(workOrder);
    }

    @Override
    @Transactional
    public void startLog(WorkOrder workOrder, User createdBy) {
        log(workOrder, null, createdBy, Instant.now(this.clock));
    }

    /** Needs "work done" and a mechanic. The completion time is set only the first time, so a correction keeps it. */
    private static void complete(WorkOrder workOrder, Instant now) {
        if (workOrder.getWorkDone() == null || workOrder.getWorkDone().isBlank()) {
            throw new WorkDoneRequiredException();
        }
        if (workOrder.getMechanic() == null) {
            throw new MechanicRequiredException();
        }
        if (workOrder.getCompletedAt() == null) {
            workOrder.setCompletedAt(now);
        }
    }

    /**
     * The car may come in at any time, a day early too, but not while it's in the shop already. The vehicle is locked
     * by then, so a walk-in for it at the same moment waits, or is waited for here.
     */
    private void checkCanArrive(WorkOrder booking) {
        Vehicle vehicle = lockActiveVehicleAndCustomer(booking);
        this.workOrderRepository.findArrivalsByVehicle(vehicle, WorkOrderStatus.IN_SHOP).stream().findFirst()
                .ifPresent(arrival -> {
                    throw new VehicleAlreadyInShopException(arrival, this.clock.getZone(), null);
                });
    }

    /** Until its drop-off time, by the shop's clock, a booking can only be cancelled. */
    private void checkDropOffTimeHasCome(WorkOrder booking, Instant now) {
        if (LocalDateTime.ofInstant(now, this.clock.getZone()).isBefore(booking.getScheduledAt())) {
            throw new NoShowTooEarlyException(booking);
        }
    }

    /**
     * For the moves that put a car in the shop, an arrival and a reopening: an inactive vehicle or customer never has a
     * car there. The customer is the one the work is done for, who may not own the vehicle any more. Both are locked,
     * so neither can be deactivated in the meantime. The mechanic stays, even one deactivated since.
     */
    private Vehicle lockActiveVehicleAndCustomer(WorkOrder workOrder) {
        Long vehicleId = workOrder.getVehicle().getId();
        Vehicle vehicle = this.vehicleRepository.findByIdForUpdate(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));
        if (!vehicle.isActive()) {
            throw new VehicleInactiveException(vehicle);
        }
        Long customerId = workOrder.getCustomer().getId();
        Customer customer = this.customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
        if (!customer.isActive()) {
            throw new CustomerInactiveException(customer, null);
        }
        return vehicle;
    }

    /** Adds a line to the status log: from {@code from}, {@code null} on the first line, to the current status. */
    private void log(WorkOrder workOrder, WorkOrderStatus from, User changedBy, Instant changedAt) {
        this.statusChangeRepository.save(
                new WorkOrderStatusChange(workOrder, from, workOrder.getStatus(), changedBy, changedAt));
    }
}
