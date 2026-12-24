package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.dto.NewVehicleDto;
import mk.ukim.finki.autocare.model.dto.OwnerChangeDto;
import mk.ukim.finki.autocare.model.dto.VehicleChoiceResponse;
import mk.ukim.finki.autocare.model.dto.VehicleDto;
import mk.ukim.finki.autocare.model.dto.VehicleLookupResponse;
import mk.ukim.finki.autocare.model.dto.VehicleResponse;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.model.exceptions.CustomerInactiveException;
import mk.ukim.finki.autocare.model.exceptions.CustomerNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.MakeNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.PlateAlreadyExistsException;
import mk.ukim.finki.autocare.model.exceptions.SortNotSupportedException;
import mk.ukim.finki.autocare.model.exceptions.UnfinishedWork;
import mk.ukim.finki.autocare.model.exceptions.VehicleHasUnfinishedWorkException;
import mk.ukim.finki.autocare.model.exceptions.VehicleInUseException;
import mk.ukim.finki.autocare.model.exceptions.VehicleNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.VinAlreadyExistsException;
import mk.ukim.finki.autocare.model.exceptions.YearOutOfRangeException;
import mk.ukim.finki.autocare.model.validation.PlateRules;
import mk.ukim.finki.autocare.model.validation.VinRules;
import mk.ukim.finki.autocare.repository.CustomerRepository;
import mk.ukim.finki.autocare.repository.MakeRepository;
import mk.ukim.finki.autocare.repository.VehicleRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository.WorkOrderCount;
import mk.ukim.finki.autocare.service.VehicleService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class VehicleServiceImpl implements VehicleService {

    /** The oldest year a vehicle may have; the newest is next year. */
    static final int MIN_YEAR = 1950;

    /** The fields the list can be sorted by, and the properties each one sorts on. */
    private static final Map<String, List<String>> SORT_FIELDS = Map.of(
            "plate", List.of("plateKey"),
            "make", List.of("make.name"),
            "model", List.of("model"),
            "year", List.of("year"),
            "owner", List.of("owner.lastName", "owner.firstName"));

    /** The default order, by plate without spaces and dashes, also added after a chosen field. */
    private static final List<String> DEFAULT_ORDER = List.of("plateKey", "id");

    /** The one order of the plate lookup and of the vehicles for a work order: by plate without spaces and dashes. */
    private static final Sort PLATE_ORDER = Sort.by("plateKey", "id");

    private final VehicleRepository vehicleRepository;
    private final MakeRepository makeRepository;
    private final CustomerRepository customerRepository;
    private final WorkOrderRepository workOrderRepository;
    private final Clock clock;

    public VehicleServiceImpl(VehicleRepository vehicleRepository, MakeRepository makeRepository,
                              CustomerRepository customerRepository, WorkOrderRepository workOrderRepository,
                              Clock clock) {
        this.vehicleRepository = vehicleRepository;
        this.makeRepository = makeRepository;
        this.customerRepository = customerRepository;
        this.workOrderRepository = workOrderRepository;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VehicleResponse> findAll(String search, boolean includeInactive, Pageable pageable) {
        Pageable ordered = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), order(pageable.getSort()));
        String text = search == null ? "" : collapseSpaces(search);
        Page<Vehicle> vehicles = this.vehicleRepository.search(LikePatterns.contains(PlateRules.searchKey(text)),
                LikePatterns.contains(text), includeInactive, ordered);

        List<Long> ids = vehicles.map(Vehicle::getId).getContent();
        Map<Long, Long> workOrderCounts = ids.isEmpty() ? Map.of()
                : this.workOrderRepository.countByVehicleIds(ids).stream()
                .collect(Collectors.toMap(WorkOrderCount::getRecordId, WorkOrderCount::getWorkOrderCount));
        return vehicles.map(vehicle -> VehicleResponse.from(vehicle,
                workOrderCounts.getOrDefault(vehicle.getId(), 0L)));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VehicleLookupResponse> lookup(String plate, boolean includeInactive, Pageable pageable) {
        Pageable ordered = inPlateOrder(pageable);
        String key = PlateRules.searchKey(plate);
        if (key.isEmpty()) {
            return Page.empty(ordered);
        }
        return this.vehicleRepository.lookup(LikePatterns.contains(key), includeInactive, ordered)
                .map(VehicleLookupResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VehicleChoiceResponse> findForWorkOrder(String search, Pageable pageable) {
        Pageable ordered = inPlateOrder(pageable);
        String text = search == null ? "" : collapseSpaces(search);
        Page<Vehicle> vehicles = this.vehicleRepository.searchForWorkOrder(
                LikePatterns.contains(PlateRules.searchKey(text)), LikePatterns.contains(text), ordered);
        Set<Long> inShop = this.vehicleRepository.findIdsWithWorkOrderIn(
                vehicles.map(Vehicle::getId).getContent(), WorkOrderStatus.IN_SHOP);
        return vehicles.map(vehicle -> VehicleChoiceResponse.from(vehicle, inShop.contains(vehicle.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public VehicleResponse findById(Long id) {
        return response(getVehicle(id));
    }

    @Override
    @Transactional
    public VehicleResponse add(NewVehicleDto dto) {
        Customer owner = getActiveCustomer(dto.ownerId());
        Vehicle vehicle = new Vehicle();
        apply(vehicle, dto.fields());
        vehicle.setOwner(owner);
        return VehicleResponse.from(this.vehicleRepository.save(vehicle), 0);
    }

    @Override
    @Transactional
    public VehicleResponse edit(Long id, VehicleDto dto) {
        Vehicle vehicle = getVehicle(id);
        apply(vehicle, dto);
        return response(vehicle);
    }

    /** Choosing the current owner again changes nothing, so it's fine while the car is in the shop or booked too. */
    @Override
    @Transactional
    public VehicleResponse changeOwner(Long id, OwnerChangeDto dto) {
        Vehicle vehicle = getForUpdate(id);
        if (!vehicle.getOwner().getId().equals(dto.ownerId())) {
            UnfinishedWork unfinished = findUnfinishedWork(vehicle);
            if (!unfinished.isEmpty()) {
                throw VehicleHasUnfinishedWorkException.onChangeOwner(vehicle, unfinished);
            }
        }
        vehicle.setOwner(getActiveCustomer(dto.ownerId()));
        return response(vehicle);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Vehicle vehicle = getForUpdate(id);
        long workOrderCount = this.workOrderRepository.countByVehicle(vehicle);
        if (workOrderCount > 0) {
            throw new VehicleInUseException(vehicle, workOrderCount);
        }
        this.vehicleRepository.delete(vehicle);
    }

    @Override
    @Transactional
    public VehicleResponse deactivate(Long id) {
        Vehicle vehicle = getForUpdate(id);
        UnfinishedWork unfinished = findUnfinishedWork(vehicle);
        if (!unfinished.isEmpty()) {
            throw VehicleHasUnfinishedWorkException.onDeactivate(vehicle, unfinished);
        }
        vehicle.setActive(false);
        return response(vehicle);
    }

    @Override
    @Transactional
    public VehicleResponse reactivate(Long id) {
        Vehicle vehicle = getVehicle(id);
        vehicle.setActive(true);
        return response(vehicle);
    }

    private Vehicle getVehicle(Long id) {
        return this.vehicleRepository.findById(id).orElseThrow(() -> new VehicleNotFoundException(id));
    }

    /** Locked, so the car can't come in or be booked while the vehicle is being deactivated, deleted or moved. */
    private Vehicle getForUpdate(Long id) {
        return this.vehicleRepository.findByIdForUpdate(id).orElseThrow(() -> new VehicleNotFoundException(id));
    }

    /**
     * What the car is in the shop and booked for. There can be two unfinished work orders in the shop, an old one
     * reopened next to a new one, and any number of open bookings.
     */
    private UnfinishedWork findUnfinishedWork(Vehicle vehicle) {
        return new UnfinishedWork(this.workOrderRepository.findArrivalsByVehicle(vehicle, WorkOrderStatus.IN_SHOP),
                this.workOrderRepository.findOpenBookingsByVehicle(vehicle), this.clock.getZone());
    }

    private VehicleResponse response(Vehicle vehicle) {
        return VehicleResponse.from(vehicle, this.workOrderRepository.countByVehicle(vehicle));
    }

    /** The customer, who must be active to own a vehicle that is added or moved. */
    private Customer getActiveCustomer(Long id) {
        Customer customer = this.customerRepository.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
        if (!customer.isActive()) {
            throw new CustomerInactiveException(customer);
        }
        return customer;
    }

    /**
     * Checks the year, the make and that no other vehicle has the plate or the VIN, then sets the fields.
     * Nothing is changed before every check has passed, so a refused edit leaves the vehicle as it was.
     */
    private void apply(Vehicle vehicle, VehicleDto dto) {
        checkYear(dto.year());
        Make make = this.makeRepository.findById(dto.makeId()).orElseThrow(() -> new MakeNotFoundException(dto.makeId()));

        String plate = PlateRules.normalize(dto.plate());
        String plateKey = PlateRules.key(plate);
        Optional<Vehicle> samePlate = vehicle.getId() == null
                ? this.vehicleRepository.findByPlateKey(plateKey)
                : this.vehicleRepository.findByPlateKeyAndIdNot(plateKey, vehicle.getId());
        samePlate.ifPresent(existing -> {
            throw new PlateAlreadyExistsException(existing);
        });

        String vin = VinRules.normalize(dto.vin());
        if (vin != null) {
            Optional<Vehicle> sameVin = vehicle.getId() == null
                    ? this.vehicleRepository.findByVin(vin)
                    : this.vehicleRepository.findByVinAndIdNot(vin, vehicle.getId());
            sameVin.ifPresent(existing -> {
                throw new VinAlreadyExistsException(existing);
            });
        }

        vehicle.setPlate(plate);
        vehicle.setPlateKey(plateKey);
        vehicle.setMake(make);
        vehicle.setModel(collapseSpaces(dto.model()));
        vehicle.setYear(dto.year());
        vehicle.setVin(vin);
        vehicle.setFuelType(dto.fuelType());
        vehicle.setNotes(emptyToNull(dto.notes()));
    }

    /** From 1950 to next year, in the shop's time zone. */
    private void checkYear(int year) {
        int nextYear = Year.now(this.clock).getValue() + 1;
        if (year < MIN_YEAR || year > nextYear) {
            throw new YearOutOfRangeException(MIN_YEAR, nextYear);
        }
    }

    /** The requested page, for a list that is always sorted by plate: any other order is refused. */
    private static Pageable inPlateOrder(Pageable pageable) {
        pageable.getSort().stream().findFirst().ifPresent(order -> {
            throw new SortNotSupportedException(order.getProperty());
        });
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), PLATE_ORDER);
    }

    /**
     * The requested order, refused if it uses a field the list doesn't offer, followed by the default order.
     * Sorting by owner means by the owner's last name, then first name.
     */
    private static Sort order(Sort requested) {
        List<Sort.Order> orders = new ArrayList<>();
        for (Sort.Order order : requested) {
            List<String> properties = SORT_FIELDS.get(order.getProperty());
            if (properties == null) {
                throw new SortNotSupportedException(order.getProperty());
            }
            properties.forEach(property -> orders.add(new Sort.Order(order.getDirection(), property)));
        }
        for (String property : DEFAULT_ORDER) {
            if (orders.stream().noneMatch(order -> order.getProperty().equals(property))) {
                orders.add(Sort.Order.asc(property));
            }
        }
        return Sort.by(orders);
    }

    /** "  Golf   Variant " → "Golf Variant" */
    private static String collapseSpaces(String text) {
        return text.strip().replaceAll("\\s+", " ");
    }

    /** Spaces at the ends removed; an empty value is saved as empty ({@code NULL}). */
    private static String emptyToNull(String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }
}
