package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.BookingDto;
import mk.ukim.finki.autocare.model.dto.BookingResponse;
import mk.ukim.finki.autocare.model.dto.MechanicChangeDto;
import mk.ukim.finki.autocare.model.dto.MyWorkOrderCardResponse;
import mk.ukim.finki.autocare.model.dto.NewBookingDto;
import mk.ukim.finki.autocare.model.dto.NewWalkInDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderCardResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderCreatedResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDetailResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDto;

import java.time.LocalDate;
import java.util.List;

/** The shop's work orders. Their status is changed only through {@link WorkOrderStatusService}. */
public interface WorkOrderService {

    /**
     * The admin's board: the unfinished work orders in the shop and the ones completed today, never a cancelled one.
     * "Completed today" goes by the last move to completed, so an old work order that was reopened and completed again
     * today is there too. The car that came in last is first. The filter and the search work together.
     *
     * @param mechanicId only this person's work orders, the admin's own included; {@code null} for everyone's
     * @param unassigned {@code true}: only the work orders without a mechanic
     * @param search     part of the plate, spaces and dashes ignored; empty or {@code null} for every plate
     */
    List<WorkOrderCardResponse> findBoard(Long mechanicId, boolean unassigned, String search);

    /**
     * The user's own board: as {@link #findBoard}, but only the work orders assigned to them, with the customer's name
     * and phone. Before those come the bookings assigned to them whose car hasn't come yet, however far ahead and also
     * when their time has passed. The earliest booking is first.
     *
     * @param userId the logged-in user
     */
    List<MyWorkOrderCardResponse> findMine(Long userId);

    /**
     * The admin's week calendar: everything booked for a time in one week, Monday to Sunday, whatever has become of it
     * since. A car that has arrived is still at its booked time. The earliest is first.
     *
     * @param week any day of the week
     */
    List<BookingResponse> findBookings(LocalDate week);

    /**
     * Opens a work order for a car that came in without a booking. It starts as open, for the vehicle's current
     * owner, and its status log gets the first line. Refused when the vehicle or its owner is inactive, when the
     * car is already in the shop, and when the chosen mechanic is deactivated.
     *
     * @param userId the logged-in user who adds it
     */
    WorkOrderCreatedResponse addWalkIn(Long userId, NewWalkInDto dto);

    /**
     * Books a car for the vehicle's current owner. It starts as booked, and its status log gets the first line. Refused
     * when the vehicle or its owner is inactive, when the time has passed, when the same car is already booked for that
     * time, and when the chosen mechanic is deactivated. A car that is in the shop today can be booked.
     *
     * @param userId the logged-in user who adds it
     */
    WorkOrderCreatedResponse addBooking(Long userId, NewBookingDto dto);

    /**
     * Changes the time and the reason of a booking, until the car comes. A new time follows the same rules as in
     * {@link #addBooking}; an unchanged one isn't checked again.
     */
    WorkOrderDetailResponse editBooking(Long id, BookingDto dto);

    /**
     * Everything the work order's page shows, whatever its status. The admin may open any work order, a mechanic only
     * the ones assigned to them.
     *
     * @param userId the logged-in user who opens it
     */
    WorkOrderDetailResponse findById(Long id, Long userId);

    /**
     * Saves the work done, parts, mileage and notes, as the admin or the assigned mechanic. Refused when the work
     * order isn't an unfinished one in the shop, and when someone has changed any of these since the form was loaded.
     * A refused save changes nothing.
     *
     * @param userId the logged-in user who saves it
     */
    WorkOrderDetailResponse edit(Long id, Long userId, WorkOrderDto dto);

    /**
     * Gives a booking, or an unfinished work order in the shop, to an active mechanic or the admin, or to nobody. The
     * status stays.
     */
    WorkOrderDetailResponse assign(Long id, MechanicChangeDto dto);
}
