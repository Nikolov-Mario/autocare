package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.dto.DashboardResponse;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository.StatusCount;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Which day the dashboard takes for today, and its numbers when there's nothing to count. What's in its lists is in
 * {@code DashboardApiTest}.
 */
@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    private static final ZoneId SKOPJE = ZoneId.of("Europe/Skopje");

    @Mock
    private WorkOrderRepository workOrderRepository;

    /** Midnight in the shop is 23:00 UTC of the day before in the winter, and 22:00 in the summer. */
    @ParameterizedTest
    @CsvSource({
            "2026-12-25T22:59:59.999Z, 2026-12-25",
            "2026-12-25T23:00:00Z,     2026-12-26",
            "2026-12-26T22:59:59.999Z, 2026-12-26",
            "2026-07-14T21:59:59.999Z, 2026-07-14",
            "2026-07-14T22:00:00Z,     2026-07-15",
            // The clock goes forward on 29.03. at 02:00 and back on 25.10. at 03:00.
            "2026-03-28T23:00:00Z,     2026-03-29",
            "2026-03-29T21:59:59.999Z, 2026-03-29",
            "2026-10-24T22:00:00Z,     2026-10-25",
            "2026-10-25T22:59:59.999Z, 2026-10-25"})
    void today_isTheDayByTheShopsClock_fromMidnightToMidnight(Instant now, LocalDate today) {
        dashboardAt(now);

        verify(this.workOrderRepository).findBookedFor(today.atStartOfDay(), today.plusDays(1).atStartOfDay());
        verify(this.workOrderRepository).findOpenBookingsBefore(today.atStartOfDay());
    }

    @Test
    void withNothingBooked_andNoCarInTheShop_theListsAreEmpty_andEveryNumberIsZero() {
        DashboardResponse dashboard = dashboardAt(Instant.parse("2026-12-26T10:00:00Z"));

        assertThat(dashboard.todaysBookings()).isEmpty();
        assertThat(dashboard.unmarkedBookings()).isEmpty();
        assertThat(dashboard.inShop()).containsExactly(entry(WorkOrderStatus.OPEN, 0L),
                entry(WorkOrderStatus.IN_PROGRESS, 0L), entry(WorkOrderStatus.WAITING_FOR_PARTS, 0L));
        assertThat(dashboard.unassigned()).isZero();
    }

    /** The database gives only the statuses that some work order has, in any order. */
    @Test
    void aStatusThatNoWorkOrderHas_isZero_andTheUnassignedAreCountedOverAllThree() {
        when(this.workOrderRepository.countByStatuses(WorkOrderStatus.IN_SHOP)).thenReturn(
                List.of(count(WorkOrderStatus.WAITING_FOR_PARTS, 4, 1), count(WorkOrderStatus.OPEN, 7, 3)));

        DashboardResponse dashboard = dashboardAt(Instant.parse("2026-12-26T10:00:00Z"));

        assertThat(dashboard.inShop()).containsExactly(entry(WorkOrderStatus.OPEN, 7L),
                entry(WorkOrderStatus.IN_PROGRESS, 0L), entry(WorkOrderStatus.WAITING_FOR_PARTS, 4L));
        assertThat(dashboard.unassigned()).isEqualTo(4);
    }

    private DashboardResponse dashboardAt(Instant now) {
        return new DashboardServiceImpl(this.workOrderRepository, Clock.fixed(now, SKOPJE)).getDashboard();
    }

    private static StatusCount count(WorkOrderStatus status, long workOrders, long unassigned) {
        return new StatusCount() {
            @Override
            public WorkOrderStatus getStatus() {
                return status;
            }

            @Override
            public long getWorkOrderCount() {
                return workOrders;
            }

            @Override
            public long getUnassignedCount() {
                return unassigned;
            }
        };
    }
}
