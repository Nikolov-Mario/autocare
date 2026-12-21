package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.dto.NewWalkInDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderCreatedResponse;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.model.exceptions.CustomerInactiveException;
import mk.ukim.finki.autocare.model.exceptions.MechanicInactiveException;
import mk.ukim.finki.autocare.model.exceptions.UserNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.VehicleAlreadyInShopException;
import mk.ukim.finki.autocare.model.exceptions.VehicleInactiveException;
import mk.ukim.finki.autocare.model.exceptions.VehicleNotFoundException;
import mk.ukim.finki.autocare.repository.UserRepository;
import mk.ukim.finki.autocare.repository.VehicleRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.service.WorkOrderService;
import mk.ukim.finki.autocare.service.WorkOrderStatusService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
public class WorkOrderServiceImpl implements WorkOrderService {

    /** The form field the vehicle's and its owner's errors are shown under. */
    private static final String VEHICLE_FIELD = "vehicleId";

    private final WorkOrderRepository workOrderRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final WorkOrderStatusService workOrderStatusService;
    private final Clock clock;

    public WorkOrderServiceImpl(WorkOrderRepository workOrderRepository, VehicleRepository vehicleRepository,
                                UserRepository userRepository, WorkOrderStatusService workOrderStatusService,
                                Clock clock) {
        this.workOrderRepository = workOrderRepository;
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.workOrderStatusService = workOrderStatusService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public WorkOrderCreatedResponse addWalkIn(Long userId, NewWalkInDto dto) {
        User user = getUser(userId);
        Vehicle vehicle = getVehicleThatCanComeIn(dto.vehicleId());
        User mechanic = dto.mechanicId() == null ? null : getActiveMechanic(dto.mechanicId());

        WorkOrder workOrder = new WorkOrder(vehicle, vehicle.getOwner(), WorkOrderStatus.OPEN, dto.reason().strip());
        workOrder.setMechanic(mechanic);
        this.workOrderRepository.save(workOrder);
        this.workOrderStatusService.startLog(workOrder, user);
        return WorkOrderCreatedResponse.from(workOrder);
    }

    /**
     * An active vehicle of an active customer that isn't in the shop already. The vehicle is locked, so when
     * „Нов налог“ is saved twice at the same moment, the second one waits here and then finds the first.
     */
    private Vehicle getVehicleThatCanComeIn(Long id) {
        Vehicle vehicle = this.vehicleRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new VehicleNotFoundException(id));
        if (!vehicle.isActive()) {
            throw new VehicleInactiveException(vehicle, VEHICLE_FIELD);
        }
        if (!vehicle.getOwner().isActive()) {
            throw new CustomerInactiveException(vehicle.getOwner(), VEHICLE_FIELD);
        }
        this.workOrderRepository.findFirstByVehicleAndStatusInOrderByIdDesc(vehicle, WorkOrderStatus.IN_SHOP)
                .ifPresent(existing -> {
                    throw new VehicleAlreadyInShopException(existing, this.clock.getZone());
                });
        return vehicle;
    }

    /** Whoever will do the work: a mechanic or the admin, who isn't deactivated. */
    private User getActiveMechanic(Long id) {
        User mechanic = getUser(id);
        if (!mechanic.isActive()) {
            throw new MechanicInactiveException(mechanic);
        }
        return mechanic;
    }

    private User getUser(Long id) {
        return this.userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }
}
