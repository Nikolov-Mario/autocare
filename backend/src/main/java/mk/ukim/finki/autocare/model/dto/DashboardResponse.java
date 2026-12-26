package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

import java.util.List;
import java.util.Map;

/**
 * The admin's dashboard: the day at a glance.
 *
 * @param todaysBookings   everything booked for today, whatever has become of it since, the earliest first
 * @param unmarkedBookings the bookings from earlier days that nobody has marked as arrived, cancelled or a no-show,
 *                         the oldest first
 * @param inShop           how many work orders there are in each of the three unfinished statuses in the shop, also
 *                         when it's 0; the same as the cards in those columns of the board
 * @param unassigned       how many of the ones in the shop have no mechanic; bookings don't count
 */
public record DashboardResponse(
        List<BookingResponse> todaysBookings,
        List<BookingResponse> unmarkedBookings,
        Map<WorkOrderStatus, Long> inShop,
        long unassigned
) {
}
