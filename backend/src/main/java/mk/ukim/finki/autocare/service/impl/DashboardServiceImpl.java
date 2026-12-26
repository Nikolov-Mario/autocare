package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.dto.BookingResponse;
import mk.ukim.finki.autocare.model.dto.DashboardResponse;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository.StatusCount;
import mk.ukim.finki.autocare.service.DashboardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final WorkOrderRepository workOrderRepository;
    private final Clock clock;

    public DashboardServiceImpl(WorkOrderRepository workOrderRepository, Clock clock) {
        this.workOrderRepository = workOrderRepository;
        this.clock = clock;
    }

    /**
     * All the queries see the database as it was at the first one. Otherwise a car that arrives between them would
     * still be booked in the list and already counted in the shop.
     */
    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DashboardResponse getDashboard() {
        LocalDate today = LocalDate.now(this.clock);
        LocalDateTime startOfToday = today.atStartOfDay();
        List<WorkOrder> todaysBookings =
                this.workOrderRepository.findBookedFor(startOfToday, today.plusDays(1).atStartOfDay());
        List<WorkOrder> unmarkedBookings = this.workOrderRepository.findOpenBookingsBefore(startOfToday);
        List<StatusCount> counts = this.workOrderRepository.countByStatuses(WorkOrderStatus.IN_SHOP);

        return new DashboardResponse(
                todaysBookings.stream().map(BookingResponse::from).toList(),
                unmarkedBookings.stream().map(BookingResponse::from).toList(),
                countsByStatus(counts),
                counts.stream().mapToLong(StatusCount::getUnassignedCount).sum());
    }

    /** In the order of the board's columns. A status that no work order has comes with 0. */
    private static Map<WorkOrderStatus, Long> countsByStatus(List<StatusCount> counts) {
        Map<WorkOrderStatus, Long> byStatus = new EnumMap<>(WorkOrderStatus.class);
        WorkOrderStatus.IN_SHOP.forEach(status -> byStatus.put(status, 0L));
        counts.forEach(count -> byStatus.put(count.getStatus(), count.getWorkOrderCount()));
        return byStatus;
    }
}
