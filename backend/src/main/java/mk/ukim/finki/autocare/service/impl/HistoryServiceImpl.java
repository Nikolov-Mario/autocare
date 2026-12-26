package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

@Service
public class HistoryServiceImpl implements HistoryService {

    /** The one order of the history: the last completed first, and of two at the same moment the one entered later. */
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "completedAt", "id");

    private final WorkOrderRepository workOrderRepository;
    private final PartLineRepository partLineRepository;
    private final VehicleRepository vehicleRepository;

    public HistoryServiceImpl(WorkOrderRepository workOrderRepository, PartLineRepository partLineRepository,
                              VehicleRepository vehicleRepository) {
        this.workOrderRepository = workOrderRepository;
        this.partLineRepository = partLineRepository;
        this.vehicleRepository = vehicleRepository;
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
}
