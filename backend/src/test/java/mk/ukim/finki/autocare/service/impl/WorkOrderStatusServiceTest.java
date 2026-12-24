package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.dto.StatusChangeDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderStatusResponse;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.model.exceptions.CustomerInactiveException;
import mk.ukim.finki.autocare.model.exceptions.MechanicRequiredException;
import mk.ukim.finki.autocare.model.exceptions.NoShowTooEarlyException;
import mk.ukim.finki.autocare.model.exceptions.StatusMoveAdminOnlyException;
import mk.ukim.finki.autocare.model.exceptions.StatusMoveNotAllowedException;
import mk.ukim.finki.autocare.model.exceptions.VehicleAlreadyInShopException;
import mk.ukim.finki.autocare.model.exceptions.VehicleInactiveException;
import mk.ukim.finki.autocare.model.exceptions.WorkDoneRequiredException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderNotAssignedToYouException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderStatusChangedException;
import mk.ukim.finki.autocare.repository.CustomerRepository;
import mk.ukim.finki.autocare.repository.UserRepository;
import mk.ukim.finki.autocare.repository.VehicleRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.repository.WorkOrderStatusChangeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.BOOKED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.NO_SHOW;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.WAITING_FOR_PARTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The status rules in the service: every move of a booking and of a car in the shop, and who may make it, what an
 * arrival, a no-show, completing and reopening need, moves from an outdated screen, and the status log.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WorkOrderStatusServiceTest {

    private static final Long ID = 1L;
    private static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");

    /** One row of the business spec's tables for the booked and the in-shop stage, written out by hand. */
    private record Move(WorkOrderStatus from, WorkOrderStatus to, boolean adminOnly) {
    }

    private static final List<Move> MOVES = List.of(
            new Move(BOOKED, OPEN, true),
            new Move(BOOKED, CANCELLED, true),
            new Move(BOOKED, NO_SHOW, true),
            new Move(OPEN, IN_PROGRESS, false),
            new Move(IN_PROGRESS, WAITING_FOR_PARTS, false),
            new Move(WAITING_FOR_PARTS, IN_PROGRESS, false),
            new Move(IN_PROGRESS, COMPLETED, false),
            new Move(OPEN, CANCELLED, true),
            new Move(IN_PROGRESS, CANCELLED, true),
            new Move(WAITING_FOR_PARTS, CANCELLED, true),
            new Move(COMPLETED, IN_PROGRESS, true));

    @Mock
    private WorkOrderRepository workOrderRepository;

    @Mock
    private WorkOrderStatusChangeRepository statusChangeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private CustomerRepository customerRepository;

    private MutableClock clock;
    private WorkOrderStatusServiceImpl service;

    private User admin;
    private User marko;
    private User stefan;
    private Vehicle golf;
    private Customer customer;

    @BeforeEach
    void setUp() {
        this.clock = new MutableClock(NOW, ZoneId.of("Europe/Skopje"));
        this.service = new WorkOrderStatusServiceImpl(this.workOrderRepository, this.statusChangeRepository,
                this.userRepository, this.vehicleRepository, this.customerRepository, this.clock);
        this.admin = user(10L, "Никола Трајковски", Role.ROLE_ADMIN);
        this.marko = user(11L, "Марко Петровски", Role.ROLE_MECHANIC);
        this.stefan = user(12L, "Стефан Илиевски", Role.ROLE_MECHANIC);

        this.customer = new Customer("Зоран", "Димовски", "+38970123456");
        this.customer.setId(30L);
        this.golf = new Vehicle("SK 1234 AB", "SK1234AB", new Make("Volkswagen"), "Golf", 2015, this.customer);
        this.golf.setId(20L);
        when(this.customerRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(this.customer));
        when(this.vehicleRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(this.golf));
    }

    static List<Move> moves() {
        return MOVES;
    }

    @ParameterizedTest
    @MethodSource("moves")
    void theAdmin_mayMakeEveryMove_onAColleaguesWorkOrder(Move move) {
        WorkOrder workOrder = workOrder(move.from(), this.marko);

        WorkOrderStatusResponse response = change(this.admin, move);

        assertThat(response.id()).isEqualTo(ID);
        assertThat(response.status()).isEqualTo(move.to());
        assertThat(workOrder.getStatus()).isEqualTo(move.to());
        assertLogged(move.from(), move.to(), this.admin);
    }

    @ParameterizedTest
    @MethodSource("moves")
    void theAssignedMechanic_mayMakeOnlyTheMovesThatAreNotTheAdmins(Move move) {
        WorkOrder workOrder = workOrder(move.from(), this.marko);

        if (move.adminOnly()) {
            assertThatThrownBy(() -> change(this.marko, move))
                    .isInstanceOfSatisfying(StatusMoveAdminOnlyException.class, ex -> {
                        assertThat(ex.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                        assertThat(ex.getCode()).isEqualTo("STATUS_MOVE_ADMIN_ONLY");
                        assertThat(ex.getDetails())
                                .isEqualTo(Map.of("fromStatus", move.from(), "status", move.to()));
                    });
            assertUnchanged(workOrder, move.from());
        } else {
            assertThat(change(this.marko, move).status()).isEqualTo(move.to());
            assertLogged(move.from(), move.to(), this.marko);
        }
    }

    @ParameterizedTest
    @MethodSource("moves")
    void anotherMechanic_mayMakeNoMove(Move move) {
        WorkOrder workOrder = workOrder(move.from(), this.marko);

        assertNotTheirs(() -> change(this.stefan, move));
        assertUnchanged(workOrder, move.from());
    }

    @ParameterizedTest
    @MethodSource("moves")
    void aMechanic_mayMakeNoMove_onAnUnassignedWorkOrder(Move move) {
        WorkOrder workOrder = workOrder(move.from(), null);

        assertNotTheirs(() -> change(this.marko, move));
        assertUnchanged(workOrder, move.from());
    }

    /** Every pair of statuses that isn't in the table, the same status again and the booking's statuses included. */
    @Test
    void anyOtherPairOfStatuses_isNoMove_evenForTheAdmin() {
        for (WorkOrderStatus from : WorkOrderStatus.values()) {
            for (WorkOrderStatus to : WorkOrderStatus.values()) {
                if (MOVES.stream().anyMatch(move -> move.from() == from && move.to() == to)) {
                    continue;
                }
                WorkOrder workOrder = workOrder(from, this.marko);
                for (User user : List.of(this.admin, this.marko)) {
                    assertThatThrownBy(() -> this.service.changeStatus(ID, user.getId(), new StatusChangeDto(from, to)))
                            .as("%s → %s by %s", from, to, user.getName())
                            .isInstanceOfSatisfying(StatusMoveNotAllowedException.class, ex -> {
                                assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                                assertThat(ex.getCode()).isEqualTo("STATUS_MOVE_NOT_ALLOWED");
                                assertThat(ex.getDetails()).isEqualTo(Map.of("fromStatus", from, "status", to));
                            });
                    assertUnchanged(workOrder, from);
                }
            }
        }
    }

    /** A car can come a day early, and a customer can call to cancel long before or after the drop-off time. */
    @ParameterizedTest
    @ValueSource(ints = {-30, -1, 0, 1, 400})
    void arrive_andCancelABooking_workAtAnyTime(int daysFromNow) {
        for (WorkOrderStatus to : List.of(OPEN, CANCELLED)) {
            booking(LocalDateTime.now(this.clock).plusDays(daysFromNow));

            assertThat(change(this.admin, BOOKED, to).status()).isEqualTo(to);
        }
    }

    @Test
    void arrive_keepsTheReason_theMechanicAndTheBookedTime() {
        LocalDateTime tomorrow = LocalDateTime.parse("2026-12-22T09:00");
        WorkOrder booking = booking(tomorrow);

        assertThat(change(this.admin, BOOKED, OPEN).completedAt()).isNull();

        assertThat(booking.getReason()).isEqualTo("Чука напред лево при кочење");
        assertThat(booking.getMechanic()).isSameAs(this.marko);
        assertThat(booking.getScheduledAt()).isEqualTo(tomorrow);
        assertLogged(BOOKED, OPEN, this.admin);
    }

    /** As with a walk-in, but there is no form here, so the error isn't under a field. */
    @Test
    void arrive_whileTheCarIsInTheShop_isRefused_namingTheJobThatIsThere() {
        WorkOrder booking = workOrder(BOOKED, this.marko);
        WorkOrder job = new WorkOrder(this.golf, this.customer, WAITING_FOR_PARTS, "Не работи климата");
        job.setId(2L);
        when(this.workOrderRepository.findArrivalsByVehicle(this.golf, WorkOrderStatus.IN_SHOP)).thenReturn(List.of(
                new WorkOrderStatusChange(job, null, OPEN, this.admin, Instant.parse("2026-12-18T23:00:00Z"))));

        assertThatThrownBy(() -> change(this.admin, BOOKED, OPEN))
                .isInstanceOfSatisfying(VehicleAlreadyInShopException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("VEHICLE_ALREADY_IN_SHOP");
                    assertThat(ex.getField()).isNull();
                    assertThat(ex.getMessage()).isEqualTo("Возилото SK 1234 AB е веќе во сервисот: "
                            + "налог од 19.12.2026, „Чека делови“ (Не работи климата).");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("vehicleId", 20L, "plate", "SK 1234 AB",
                            "workOrderId", 2L, "status", WAITING_FOR_PARTS));
                });
        assertUnchanged(booking, BOOKED);
    }

    @Test
    void arrive_whileTheVehicleOrTheCustomerIsInactive_isRefused_theVehicleFirst() {
        WorkOrder booking = workOrder(BOOKED, this.marko);
        this.golf.setActive(false);
        this.customer.setActive(false);

        assertThatThrownBy(() -> change(this.admin, BOOKED, OPEN))
                .isInstanceOfSatisfying(VehicleInactiveException.class, ex -> assertThat(ex.getField()).isNull());
        this.golf.setActive(true);
        assertThatThrownBy(() -> change(this.admin, BOOKED, OPEN))
                .isInstanceOfSatisfying(CustomerInactiveException.class, ex -> assertThat(ex.getField()).isNull());
        assertUnchanged(booking, BOOKED);
    }

    /** It's 11:00 in the shop. The spec's own example: a booking for Friday can't be a no-show on Wednesday. */
    @ParameterizedTest
    @CsvSource({"2026-12-21T11:01, 21.12.2026 во 11:01", "2026-12-23T09:00, 23.12.2026 во 09:00"})
    void noShow_beforeTheDropOffTime_isRefused_sayingWhenItIs(LocalDateTime scheduledAt, String time) {
        WorkOrder booking = booking(scheduledAt);

        assertThatThrownBy(() -> change(this.admin, BOOKED, NO_SHOW))
                .isInstanceOfSatisfying(NoShowTooEarlyException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("NO_SHOW_TOO_EARLY");
                    assertThat(ex.getField()).isNull();
                    assertThat(ex.getMessage()).isEqualTo("Терминот е на " + time + ", па „Не се појави“ може да се "
                            + "означи дури тогаш. Ако клиентот откажал, откажете го терминот.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("workOrderId", ID, "scheduledAt", scheduledAt));
                });
        assertUnchanged(booking, BOOKED);
    }

    @Test
    void noShow_isAllowed_fromTheExactDropOffMinuteOn() {
        booking(LocalDateTime.parse("2026-12-21T11:01"));
        this.clock.advance(Duration.ofSeconds(59));
        assertThatThrownBy(() -> change(this.admin, BOOKED, NO_SHOW)).isInstanceOf(NoShowTooEarlyException.class);

        this.clock.advance(Duration.ofSeconds(1));

        assertThat(change(this.admin, BOOKED, NO_SHOW).status()).isEqualTo(NO_SHOW);
    }

    /** In summer the shop is two hours ahead of UTC, so 07:00 UTC is 09:00 there. */
    @Test
    void noShow_goesByTheShopsClock_inSummerToo() {
        this.clock.advance(Duration.between(NOW, Instant.parse("2027-07-01T06:59:59Z")));
        booking(LocalDateTime.parse("2027-07-01T09:00"));
        assertThatThrownBy(() -> change(this.admin, BOOKED, NO_SHOW)).isInstanceOf(NoShowTooEarlyException.class);

        this.clock.advance(Duration.ofSeconds(1));

        assertThat(change(this.admin, BOOKED, NO_SHOW).status()).isEqualTo(NO_SHOW);
    }

    @Test
    void start_ofAnUnassignedWorkOrder_isAllowedForTheAdmin() {
        workOrder(OPEN, null);

        assertThat(change(this.admin, OPEN, IN_PROGRESS).status()).isEqualTo(IN_PROGRESS);
    }

    @Test
    void complete_setsTheCompletionTime_whichIsTheLogLinesToo() {
        WorkOrder workOrder = workOrder(IN_PROGRESS, this.marko);

        WorkOrderStatusResponse response = change(this.marko, IN_PROGRESS, COMPLETED);

        assertThat(response.completedAt()).isEqualTo(NOW);
        assertThat(workOrder.getCompletedAt()).isEqualTo(NOW);
        assertLogged(IN_PROGRESS, COMPLETED, this.marko);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\n \t\n"})
    void complete_withoutWorkDone_isRefused_forTheAdminToo(String workDone) {
        WorkOrder workOrder = workOrder(IN_PROGRESS, this.marko);
        workOrder.setWorkDone(workDone);

        for (User user : List.of(this.marko, this.admin)) {
            assertThatThrownBy(() -> change(user, IN_PROGRESS, COMPLETED))
                    .isInstanceOfSatisfying(WorkDoneRequiredException.class, ex -> {
                        assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                        assertThat(ex.getCode()).isEqualTo("WORK_DONE_REQUIRED");
                        assertThat(ex.getField()).isEqualTo("workDone");
                    });
        }
        assertUnchanged(workOrder, IN_PROGRESS);
        assertThat(workOrder.getCompletedAt()).isNull();
    }

    @Test
    void complete_withoutAMechanic_isRefused_evenForTheAdmin() {
        WorkOrder workOrder = workOrder(IN_PROGRESS, null);

        assertThatThrownBy(() -> change(this.admin, IN_PROGRESS, COMPLETED))
                .isInstanceOfSatisfying(MechanicRequiredException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("MECHANIC_REQUIRED");
                    assertThat(ex.getField()).isEqualTo("mechanicId");
                });
        assertUnchanged(workOrder, IN_PROGRESS);
    }

    @Test
    void complete_withoutWorkDoneAndMechanic_asksForTheWorkDoneFirst() {
        workOrder(IN_PROGRESS, null).setWorkDone(null);

        assertThatThrownBy(() -> change(this.admin, IN_PROGRESS, COMPLETED))
                .isInstanceOf(WorkDoneRequiredException.class);
    }

    @Test
    void complete_whenTheAdminDidTheWork_isAllowed() {
        workOrder(IN_PROGRESS, this.admin);

        assertThat(change(this.admin, IN_PROGRESS, COMPLETED).status()).isEqualTo(COMPLETED);
    }

    @Test
    void completingAgainAfterAReopen_keepsTheFirstCompletionTime() {
        WorkOrder workOrder = workOrder(IN_PROGRESS, this.marko);
        change(this.marko, IN_PROGRESS, COMPLETED);
        this.clock.advance(Duration.ofDays(7));

        assertThat(change(this.admin, COMPLETED, IN_PROGRESS).completedAt()).isEqualTo(NOW);
        this.clock.advance(Duration.ofHours(1));
        assertThat(change(this.marko, IN_PROGRESS, COMPLETED).completedAt()).isEqualTo(NOW);

        assertThat(workOrder.getCompletedAt()).isEqualTo(NOW);
    }

    @Test
    void reopen_keepsTheMechanic_evenOneDeactivatedSince_andTheirJobCanBeCompletedAgain() {
        WorkOrder workOrder = workOrder(COMPLETED, this.marko);
        this.marko.setActive(false);

        change(this.admin, COMPLETED, IN_PROGRESS);
        assertThat(workOrder.getMechanic()).isSameAs(this.marko);

        change(this.admin, IN_PROGRESS, COMPLETED);
        assertThat(workOrder.getMechanic()).isSameAs(this.marko);
    }

    @Test
    void reopen_whileTheVehicleIsInactive_isRefused_namingIt_andBeforeAnInactiveCustomer() {
        WorkOrder workOrder = workOrder(COMPLETED, this.marko);
        this.golf.setActive(false);
        this.customer.setActive(false);

        assertThatThrownBy(() -> change(this.admin, COMPLETED, IN_PROGRESS))
                .isInstanceOfSatisfying(VehicleInactiveException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("VEHICLE_INACTIVE");
                    assertThat(ex.getField()).isNull();
                    assertThat(ex.getMessage())
                            .isEqualTo("Возилото SK 1234 AB е неактивно. Прво активирајте го повторно.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("vehicleId", 20L, "plate", "SK 1234 AB"));
                });
        assertUnchanged(workOrder, COMPLETED);
    }

    @Test
    void reopen_whileTheCustomerIsInactive_isRefused_namingThem() {
        WorkOrder workOrder = workOrder(COMPLETED, this.marko);
        this.customer.setActive(false);

        assertThatThrownBy(() -> change(this.admin, COMPLETED, IN_PROGRESS))
                .isInstanceOfSatisfying(CustomerInactiveException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("CUSTOMER_INACTIVE");
                    assertThat(ex.getField()).isNull();
                    assertThat(ex.getDetails()).isEqualTo(Map.of("customerId", 30L, "name", "Зоран Димовски"));
                });
        assertUnchanged(workOrder, COMPLETED);
    }

    /** The customer who counts is the one the work was done for, not whoever owns the car now. */
    @Test
    void reopen_afterTheCarWasSold_doesNotLookAtTheNewOwner() {
        workOrder(COMPLETED, this.marko);
        Customer newOwner = new Customer("Весна", "Стојанова", "+38970999999");
        newOwner.setId(31L);
        newOwner.setActive(false);
        this.golf.setOwner(newOwner);

        assertThat(change(this.admin, COMPLETED, IN_PROGRESS).status()).isEqualTo(IN_PROGRESS);
    }

    /** Only an arrival and a reopen put a car in the shop, so only they need an active vehicle and customer. */
    @Test
    void theOtherMoves_doNotNeedAnActiveVehicleOrCustomer() {
        this.golf.setActive(false);
        this.customer.setActive(false);

        for (Move move : MOVES) {
            if (move.to() != OPEN && move.from() != COMPLETED) {
                workOrder(move.from(), this.marko);
                assertThat(change(this.admin, move).status()).as(move.toString()).isEqualTo(move.to());
            }
        }
    }

    @Test
    void aReopenedWorkOrder_canBeCancelled_andThenNothingLeavesCancelled() {
        WorkOrder workOrder = workOrder(COMPLETED, this.marko);
        change(this.admin, COMPLETED, IN_PROGRESS);

        assertThat(change(this.admin, IN_PROGRESS, CANCELLED).status()).isEqualTo(CANCELLED);

        for (WorkOrderStatus to : WorkOrderStatus.values()) {
            assertThatThrownBy(() -> change(this.admin, CANCELLED, to)).isInstanceOf(StatusMoveNotAllowedException.class);
        }
        assertThat(workOrder.getStatus()).isEqualTo(CANCELLED);
    }

    @ParameterizedTest
    @EnumSource(WorkOrderStatus.class)
    void aMoveFromAnOutdatedScreen_isRefused_sayingTheStatusNow(WorkOrderStatus now) {
        WorkOrderStatus shown = now == WAITING_FOR_PARTS ? OPEN : WAITING_FOR_PARTS;
        WorkOrder workOrder = workOrder(now, this.marko);

        assertThatThrownBy(() -> change(this.admin, shown, IN_PROGRESS))
                .isInstanceOfSatisfying(WorkOrderStatusChangedException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("WORK_ORDER_STATUS_CHANGED");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("workOrderId", ID, "status", now));
                });
        assertUnchanged(workOrder, now);
    }

    /** The spec's own example: the board still shows Чека делови, but the job is Завршен by now. */
    @Test
    void anOutdatedDrag_onACompletedWorkOrder_doesNotReopenIt() {
        WorkOrder workOrder = workOrder(COMPLETED, this.marko);

        assertThatThrownBy(() -> change(this.admin, WAITING_FOR_PARTS, IN_PROGRESS))
                .isInstanceOf(WorkOrderStatusChangedException.class)
                .hasMessage("Некој во меѓувреме го смени статусот на овој налог: сега е „Завршен“. Освежете ја страницата.");
        assertUnchanged(workOrder, COMPLETED);
    }

    @Test
    void theSecondClickOfADoubleClick_isRefusedAsOutdated() {
        workOrder(OPEN, this.marko);
        change(this.marko, OPEN, IN_PROGRESS);

        assertThatThrownBy(() -> change(this.marko, OPEN, IN_PROGRESS))
                .isInstanceOf(WorkOrderStatusChangedException.class);
        verify(this.statusChangeRepository).save(any());
    }

    /** Whose work order it is comes first, so the refusal says nothing about its status. */
    @Test
    void anotherMechanic_withAnOutdatedScreen_isStillOnlyToldThatItIsNotTheirs() {
        workOrder(COMPLETED, this.marko);

        assertNotTheirs(() -> change(this.stefan, WAITING_FOR_PARTS, IN_PROGRESS));
    }

    @Test
    void anUnknownWorkOrder_isNotFound() {
        assertThatThrownBy(() -> this.service.changeStatus(404L, this.admin.getId(),
                new StatusChangeDto(OPEN, IN_PROGRESS)))
                .isInstanceOfSatisfying(WorkOrderNotFoundException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getDetails()).isEqualTo(Map.of("workOrderId", 404L));
                });
    }

    @Test
    void startLog_writesTheFirstLine_withoutAFrom() {
        WorkOrder workOrder = workOrder(OPEN, null);

        this.service.startLog(workOrder, this.admin);

        assertLogged(null, OPEN, this.admin);
    }

    private WorkOrderStatusResponse change(User user, Move move) {
        return change(user, move.from(), move.to());
    }

    private WorkOrderStatusResponse change(User user, WorkOrderStatus from, WorkOrderStatus to) {
        return this.service.changeStatus(ID, user.getId(), new StatusChangeDto(from, to));
    }

    /** With "work done" filled in, so completing isn't refused for that. A booking was for an hour ago. */
    private WorkOrder workOrder(WorkOrderStatus status, User mechanic) {
        WorkOrder workOrder = new WorkOrder(this.golf, this.customer, status, "Чука напред лево при кочење");
        workOrder.setId(ID);
        workOrder.setMechanic(mechanic);
        workOrder.setWorkDone("Сменети плочки");
        if (status == BOOKED) {
            workOrder.setScheduledAt(LocalDateTime.now(this.clock).minusHours(1));
        }
        when(this.workOrderRepository.findByIdForUpdate(ID)).thenReturn(Optional.of(workOrder));
        return workOrder;
    }

    /** Marko's booking for this time. */
    private WorkOrder booking(LocalDateTime scheduledAt) {
        WorkOrder booking = workOrder(BOOKED, this.marko);
        booking.setScheduledAt(scheduledAt);
        return booking;
    }

    private User user(Long id, String name, Role role) {
        User user = new User("user" + id, "hash", name, role);
        user.setId(id);
        when(this.userRepository.findById(id)).thenReturn(Optional.of(user));
        return user;
    }

    private void assertLogged(WorkOrderStatus from, WorkOrderStatus to, User changedBy) {
        ArgumentCaptor<WorkOrderStatusChange> line = ArgumentCaptor.forClass(WorkOrderStatusChange.class);
        verify(this.statusChangeRepository).save(line.capture());
        assertThat(line.getValue().getWorkOrder().getId()).isEqualTo(ID);
        assertThat(line.getValue().getFromStatus()).isEqualTo(from);
        assertThat(line.getValue().getToStatus()).isEqualTo(to);
        assertThat(line.getValue().getChangedBy()).isSameAs(changedBy);
        assertThat(line.getValue().getChangedAt()).isEqualTo(NOW);
    }

    private void assertUnchanged(WorkOrder workOrder, WorkOrderStatus status) {
        assertThat(workOrder.getStatus()).isEqualTo(status);
        verify(this.statusChangeRepository, never()).save(any());
    }

    /** The same answer for an unassigned work order and a colleague's, with nothing about the work order in it. */
    private static void assertNotTheirs(Runnable move) {
        assertThatThrownBy(move::run)
                .isInstanceOfSatisfying(WorkOrderNotAssignedToYouException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(ex.getCode()).isEqualTo("WORK_ORDER_NOT_ASSIGNED_TO_YOU");
                    assertThat(ex.getMessage()).isEqualTo("Овој сервисен налог не ви е доделен вам.");
                    assertThat(ex.getDetails()).isEmpty();
                });
    }
}
