package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.dto.BookingDto;
import mk.ukim.finki.autocare.model.dto.BookingResponse;
import mk.ukim.finki.autocare.model.dto.MechanicChangeDto;
import mk.ukim.finki.autocare.model.dto.MyWorkOrderCardResponse;
import mk.ukim.finki.autocare.model.dto.NewBookingDto;
import mk.ukim.finki.autocare.model.dto.NewWalkInDto;
import mk.ukim.finki.autocare.model.dto.PartLineDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderCardResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderCreatedResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDetailResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDto;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.model.exceptions.BookingReadOnlyException;
import mk.ukim.finki.autocare.model.exceptions.BookingTimePassedException;
import mk.ukim.finki.autocare.model.exceptions.CustomerInactiveException;
import mk.ukim.finki.autocare.model.exceptions.CustomerNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.MechanicInactiveException;
import mk.ukim.finki.autocare.model.exceptions.PartLineNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.UserNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.VehicleAlreadyBookedException;
import mk.ukim.finki.autocare.model.exceptions.VehicleAlreadyInShopException;
import mk.ukim.finki.autocare.model.exceptions.VehicleInactiveException;
import mk.ukim.finki.autocare.model.exceptions.VehicleNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderEditedException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderNotAssignedToYouException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderReadOnlyException;
import mk.ukim.finki.autocare.model.validation.PlateRules;
import mk.ukim.finki.autocare.repository.CustomerRepository;
import mk.ukim.finki.autocare.repository.PartLineRepository;
import mk.ukim.finki.autocare.repository.UserRepository;
import mk.ukim.finki.autocare.repository.VehicleRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.repository.WorkOrderStatusChangeRepository;
import mk.ukim.finki.autocare.service.WorkOrderService;
import mk.ukim.finki.autocare.service.WorkOrderStatusService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

@Service
public class WorkOrderServiceImpl implements WorkOrderService {

    /** The form field the vehicle's and its owner's errors are shown under. */
    private static final String VEHICLE_FIELD = "vehicleId";

    /** A part's quantity is stored with 2 decimal places. */
    private static final int QUANTITY_SCALE = 2;

    private final WorkOrderRepository workOrderRepository;
    private final PartLineRepository partLineRepository;
    private final WorkOrderStatusChangeRepository statusChangeRepository;
    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final WorkOrderStatusService workOrderStatusService;
    private final Clock clock;

    public WorkOrderServiceImpl(WorkOrderRepository workOrderRepository, PartLineRepository partLineRepository,
                                WorkOrderStatusChangeRepository statusChangeRepository,
                                VehicleRepository vehicleRepository, CustomerRepository customerRepository,
                                UserRepository userRepository,
                                WorkOrderStatusService workOrderStatusService, Clock clock) {
        this.workOrderRepository = workOrderRepository;
        this.partLineRepository = partLineRepository;
        this.statusChangeRepository = statusChangeRepository;
        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.workOrderStatusService = workOrderStatusService;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkOrderCardResponse> findBoard(Long mechanicId, boolean unassigned, String search) {
        return onBoard(mechanicId, unassigned, search).stream().map(WorkOrderCardResponse::from).toList();
    }

    /**
     * Both queries see the database as it was at the first one. Otherwise a booking whose car arrives between them
     * would be on the board twice.
     */
    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<MyWorkOrderCardResponse> findMine(Long userId) {
        List<WorkOrder> bookings = this.workOrderRepository.findOpenBookings(userId);
        List<WorkOrder> inShop = onBoard(userId, false, null);
        return Stream.concat(bookings.stream(), inShop.stream()).map(MyWorkOrderCardResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> findBookings(LocalDate week) {
        LocalDate monday = week.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return this.workOrderRepository.findBookedFor(monday.atStartOfDay(), monday.plusWeeks(1).atStartOfDay())
                .stream().map(BookingResponse::from).toList();
    }

    @Override
    @Transactional
    public WorkOrderCreatedResponse addWalkIn(Long userId, NewWalkInDto dto) {
        User user = getUser(userId);
        lockMechanic(dto.mechanicId());
        Vehicle vehicle = lockActiveVehicle(dto.vehicleId());
        checkNotInShop(vehicle);

        WorkOrder workOrder = new WorkOrder(vehicle, vehicle.getOwner(), WorkOrderStatus.OPEN, dto.reason().strip());
        return add(workOrder, dto.mechanicId(), user);
    }

    @Override
    @Transactional
    public WorkOrderCreatedResponse addBooking(Long userId, NewBookingDto dto) {
        User user = getUser(userId);
        lockMechanic(dto.mechanicId());
        Vehicle vehicle = lockActiveVehicle(dto.vehicleId());
        LocalDateTime scheduledAt = wholeMinutes(dto.scheduledAt());
        checkCanBeBookedFor(vehicle, scheduledAt);

        WorkOrder booking = new WorkOrder(vehicle, vehicle.getOwner(), WorkOrderStatus.BOOKED, dto.reason().strip());
        booking.setScheduledAt(scheduledAt);
        return add(booking, dto.mechanicId(), user);
    }

    /**
     * The work order is locked, so the time can't change while the car is being marked as arrived. The vehicle is
     * locked for a new time only, so the same car can't get two bookings at that time at the same moment.
     */
    @Override
    @Transactional
    public WorkOrderDetailResponse editBooking(Long id, BookingDto dto) {
        WorkOrder booking = getForUpdate(id);
        if (booking.getStatus() != WorkOrderStatus.BOOKED) {
            throw new BookingReadOnlyException(booking);
        }
        LocalDateTime scheduledAt = wholeMinutes(dto.scheduledAt());
        if (!scheduledAt.equals(booking.getScheduledAt())) {
            checkCanBeBookedFor(lockVehicle(booking.getVehicle().getId()), scheduledAt);
            booking.setScheduledAt(scheduledAt);
        }
        booking.setReason(dto.reason().strip());
        return detail(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkOrderDetailResponse findById(Long id, Long userId) {
        WorkOrder workOrder = this.workOrderRepository.findById(id)
                .orElseThrow(() -> new WorkOrderNotFoundException(id));
        checkMayOpen(workOrder, userId);
        return detail(workOrder);
    }

    /**
     * The work order is locked, so an edit can't empty the work done while someone is completing it: whichever comes
     * second sees what the first one did. Whose work order it is comes first, so a mechanic learns nothing about
     * someone else's.
     */
    @Override
    @Transactional
    public WorkOrderDetailResponse edit(Long id, Long userId, WorkOrderDto dto) {
        WorkOrder workOrder = getForUpdate(id);
        checkMayOpen(workOrder, userId);
        checkUnfinishedInShop(workOrder);
        if (workOrder.getEditVersion() != dto.editVersion()) {
            throw new WorkOrderEditedException(workOrder);
        }

        Integer mileage = dto.mileageAtIntake() == null ? null : dto.mileageAtIntake().intValueExact();
        String workDone = emptyToNull(dto.workDone());
        String notes = emptyToNull(dto.internalNotes());
        boolean changed = updateParts(workOrder, dto.parts())
                || !Objects.equals(workOrder.getMileageAtIntake(), mileage)
                || !Objects.equals(workOrder.getWorkDone(), workDone)
                || !Objects.equals(workOrder.getInternalNotes(), notes);
        if (changed) {
            workOrder.setMileageAtIntake(mileage);
            workOrder.setWorkDone(workDone);
            workOrder.setInternalNotes(notes);
            workOrder.setEditVersion(workOrder.getEditVersion() + 1);
        }
        return detail(workOrder);
    }

    @Override
    @Transactional
    public WorkOrderDetailResponse assign(Long id, MechanicChangeDto dto) {
        lockMechanic(dto.mechanicId());
        WorkOrder workOrder = getForUpdate(id);
        if (workOrder.getStatus() != WorkOrderStatus.BOOKED) {
            checkUnfinishedInShop(workOrder);
        }
        workOrder.setMechanic(dto.mechanicId() == null ? null : getActiveMechanic(dto.mechanicId()));
        return detail(workOrder);
    }

    /** Saves a new work order with its mechanic, if one was chosen, and the first line of its status log. */
    private WorkOrderCreatedResponse add(WorkOrder workOrder, Long mechanicId, User createdBy) {
        workOrder.setMechanic(mechanicId == null ? null : getActiveMechanic(mechanicId));
        this.workOrderRepository.save(workOrder);
        this.workOrderStatusService.startLog(workOrder, createdBy);
        return WorkOrderCreatedResponse.from(workOrder);
    }

    private List<WorkOrder> onBoard(Long mechanicId, boolean unassigned, String plate) {
        Instant startOfToday = LocalDate.now(this.clock).atStartOfDay(this.clock.getZone()).toInstant();
        return this.workOrderRepository.findOnBoard(WorkOrderStatus.IN_SHOP, startOfToday, mechanicId, unassigned,
                LikePatterns.contains(PlateRules.searchKey(plate)));
    }

    /**
     * Makes the saved parts match the form: a line with an id changes that part, one without is a new part, and a
     * saved part that isn't in the form is removed. An unchanged part isn't touched, so it keeps who entered it.
     *
     * @return whether anything changed
     */
    private boolean updateParts(WorkOrder workOrder, List<PartLineDto> lines) {
        Map<Long, PartLine> notInForm = new HashMap<>();
        this.partLineRepository.findByWorkOrderOrderById(workOrder).forEach(part -> notInForm.put(part.getId(), part));

        boolean changed = false;
        for (PartLineDto line : lines) {
            String name = collapseSpaces(line.name());
            BigDecimal quantity = line.quantity().setScale(QUANTITY_SCALE);
            if (line.id() == null) {
                this.partLineRepository.save(new PartLine(workOrder, name, quantity));
                changed = true;
                continue;
            }
            PartLine part = notInForm.remove(line.id());
            if (part == null) {
                throw new PartLineNotFoundException(line.id());
            }
            if (!part.getName().equals(name) || part.getQuantity().compareTo(quantity) != 0) {
                part.setName(name);
                part.setQuantity(quantity);
                changed = true;
            }
        }
        this.partLineRepository.deleteAll(notInForm.values());
        return changed || !notInForm.isEmpty();
    }

    private WorkOrderDetailResponse detail(WorkOrder workOrder) {
        return WorkOrderDetailResponse.from(workOrder,
                this.partLineRepository.findByWorkOrderOrderById(workOrder),
                this.statusChangeRepository.findByWorkOrderOrderByChangedAtAscIdAsc(workOrder),
                this.workOrderRepository.findLastRecordedMileage(workOrder).orElse(null));
    }

    private WorkOrder getForUpdate(Long id) {
        return this.workOrderRepository.findByIdForUpdate(id).orElseThrow(() -> new WorkOrderNotFoundException(id));
    }

    /** The admin may open and edit any work order, a mechanic only their own. */
    private void checkMayOpen(WorkOrder workOrder, Long userId) {
        User user = getUser(userId);
        if (!user.isAdmin() && !workOrder.isAssignedTo(user)) {
            throw new WorkOrderNotAssignedToYouException();
        }
    }

    /** A completed or cancelled work order is read-only for everyone, the admin included. */
    private static void checkUnfinishedInShop(WorkOrder workOrder) {
        if (!WorkOrderStatus.IN_SHOP.contains(workOrder.getStatus())) {
            throw new WorkOrderReadOnlyException(workOrder);
        }
    }

    /**
     * An active vehicle of an active customer, for a new work order. Both are locked, the vehicle first. So when the
     * same form is saved twice at the same moment, the second one waits here and then finds the first, and neither the
     * vehicle nor its owner can be deactivated in the meantime.
     */
    private Vehicle lockActiveVehicle(Long id) {
        Vehicle vehicle = lockVehicle(id);
        if (!vehicle.isActive()) {
            throw new VehicleInactiveException(vehicle, VEHICLE_FIELD);
        }
        Long ownerId = vehicle.getOwner().getId();
        Customer owner = this.customerRepository.findByIdForUpdate(ownerId)
                .orElseThrow(() -> new CustomerNotFoundException(ownerId));
        if (!owner.isActive()) {
            throw new CustomerInactiveException(owner, VEHICLE_FIELD);
        }
        return vehicle;
    }

    private Vehicle lockVehicle(Long id) {
        return this.vehicleRepository.findByIdForUpdate(id).orElseThrow(() -> new VehicleNotFoundException(id));
    }

    /** One visit is one work order. A booking for the car doesn't count. Lock the vehicle first. */
    private void checkNotInShop(Vehicle vehicle) {
        this.workOrderRepository.findArrivalsByVehicle(vehicle, WorkOrderStatus.IN_SHOP).stream().findFirst()
                .ifPresent(arrival -> {
                    throw new VehicleAlreadyInShopException(arrival, this.clock.getZone(), VEHICLE_FIELD);
                });
    }

    /**
     * A time that hasn't passed by the shop's clock, the current minute included, and at which this car has no other
     * open booking. Other cars at the same time don't matter. Lock the vehicle first.
     */
    private void checkCanBeBookedFor(Vehicle vehicle, LocalDateTime scheduledAt) {
        if (scheduledAt.isBefore(wholeMinutes(LocalDateTime.now(this.clock)))) {
            throw new BookingTimePassedException(scheduledAt);
        }
        this.workOrderRepository
                .findFirstByVehicleAndStatusAndScheduledAt(vehicle, WorkOrderStatus.BOOKED, scheduledAt)
                .ifPresent(existing -> {
                    throw new VehicleAlreadyBookedException(existing);
                });
    }

    /** Bookings are made in whole minutes, so two for the same minute are always found to be at the same time. */
    private static LocalDateTime wholeMinutes(LocalDateTime time) {
        return time.truncatedTo(ChronoUnit.MINUTES);
    }

    /**
     * Locks whoever will do the work, if anyone, so they can't be deactivated in the meantime. It comes before any work
     * order or vehicle is locked, in the same order as when a mechanic is deactivated; otherwise the two could wait
     * for each other. Whether they exist and are active is checked later, by {@link #getActiveMechanic}.
     */
    private void lockMechanic(Long id) {
        if (id != null) {
            this.userRepository.findByIdForUpdate(id);
        }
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

    /** "  Масло   5W-30 " → "Масло 5W-30" */
    private static String collapseSpaces(String text) {
        return text.strip().replaceAll("\\s+", " ");
    }

    /** Spaces and line breaks at the ends removed; an empty value is saved as empty ({@code NULL}). */
    private static String emptyToNull(String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }
}
