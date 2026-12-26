package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.dto.HistoryResponse;
import mk.ukim.finki.autocare.model.dto.VehicleHistoryLookupResponse;
import mk.ukim.finki.autocare.model.dto.VehicleHistoryResponse;
import mk.ukim.finki.autocare.model.exceptions.VehicleNotFoundException;
import mk.ukim.finki.autocare.repository.PartLineRepository;
import mk.ukim.finki.autocare.repository.VehicleRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.service.HistoryService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class HistoryServiceImpl implements HistoryService {

    /**
     * The last completed first, and of two at the same moment the one entered later. A vehicle's history has no other
     * order.
     */
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "completedAt", "id");

    /** The fields the whole shop's history can be sorted by, and the properties each one sorts on. */
    private static final Map<String, List<String>> SORT_FIELDS = Map.of(
            "completedAt", List.of("completedAt"),
            "plate", List.of("vehicle.plateKey"),
            "make", List.of("vehicle.make.name"),
            "mechanic", List.of("mechanic.name"),
            "customer", List.of("customer.lastName", "customer.firstName"));

    private static final Pattern SPACES = Pattern.compile("[\\s\\u00A0]+");

    private final WorkOrderRepository workOrderRepository;
    private final PartLineRepository partLineRepository;
    private final VehicleRepository vehicleRepository;
    private final Clock clock;

    public HistoryServiceImpl(WorkOrderRepository workOrderRepository, PartLineRepository partLineRepository,
                              VehicleRepository vehicleRepository, Clock clock) {
        this.workOrderRepository = workOrderRepository;
        this.partLineRepository = partLineRepository;
        this.vehicleRepository = vehicleRepository;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<HistoryResponse> findAll(LocalDate from, LocalDate to, Long mechanicId, Long makeId, String search,
                                         Pageable pageable) {
        Pageable ordered = ChosenOrder.page(pageable, SORT_FIELDS, NEWEST_FIRST);
        List<Specification<WorkOrder>> filters = new ArrayList<>();
        filters.add(HistoryFilters.completed());
        if (from != null) {
            filters.add(HistoryFilters.completedFrom(startOf(from)));
        }
        if (to != null) {
            filters.add(HistoryFilters.completedBefore(startOf(to.plusDays(1))));
        }
        if (mechanicId != null) {
            filters.add(HistoryFilters.doneBy(mechanicId));
        }
        if (makeId != null) {
            filters.add(HistoryFilters.ofMake(makeId));
        }
        words(search).forEach(word -> filters.add(HistoryFilters.mentions(word)));
        return this.workOrderRepository.findAll(Specification.allOf(filters), ordered).map(HistoryResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VehicleHistoryResponse> findByVehicle(Long vehicleId, Pageable pageable) {
        return find(vehicleId, pageable, VehicleHistoryResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VehicleHistoryLookupResponse> lookupByVehicle(Long vehicleId, Pageable pageable) {
        return find(vehicleId, pageable, VehicleHistoryLookupResponse::from);
    }

    /** The parts of all the page's visits are read with one query. */
    private <T> Page<T> find(Long vehicleId, Pageable pageable, BiFunction<WorkOrder, List<PartLine>, T> toEntry) {
        Pageable ordered = FixedOrder.page(pageable, NEWEST_FIRST);
        Vehicle vehicle = this.vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));
        Page<WorkOrder> visits = this.workOrderRepository.findCompletedByVehicle(vehicle, ordered);
        Map<Long, List<PartLine>> parts = this.partLineRepository.findByWorkOrderInOrderById(visits.getContent())
                .stream().collect(Collectors.groupingBy(part -> part.getWorkOrder().getId()));
        return visits.map(visit -> toEntry.apply(visit, parts.getOrDefault(visit.getId(), List.of())));
    }

    /** When the day began in the shop's time zone. */
    private Instant startOf(LocalDate day) {
        return day.atStartOfDay(this.clock.getZone()).toInstant();
    }

    /** "  плочки   дискови " → "плочки", "дискови" */
    private static List<String> words(String search) {
        return search == null ? List.of()
                : SPACES.splitAsStream(search).filter(word -> !word.isEmpty()).distinct().toList();
    }
}
