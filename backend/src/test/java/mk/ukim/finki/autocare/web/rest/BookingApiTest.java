package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.BOOKED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.NO_SHOW;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Bookings, from „Нов термин“ until the car comes or doesn't: what is saved, which cars and times can be booked, the
 * edit, the mechanic, and the three ways a booking ends. The exact minute at which a time has passed is in
 * {@code WorkOrderServiceTest} and {@code WorkOrderStatusServiceTest}, where the clock stands still.
 * <p>
 * Phones in this class start with 0712; plates with WK.
 */
class BookingApiTest extends WorkOrderApiTestSupport {

    private User mechanic;
    private MockHttpSession mechanicSession;

    @BeforeEach
    void givenAMechanic() throws Exception {
        this.mechanicSession = logInAsMechanic("wk.mechanic", "Механичар Закажан");
        this.mechanic = this.userRepository.findByUsername("wk.mechanic").orElseThrow();
    }

    @Test
    void aBooking_isSavedAsBooked_forTheOwner_withItsTime_andItsFirstLogLine() throws Exception {
        Customer owner = customer("Блаже", "Закажува", "071 200 001");
        Vehicle car = car("WK 100", owner);
        Instant before = now();

        ResultActions answer = book(this.admin, car, inDays(4, 9), "  Чука напред лево  ", this.mechanic)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BOOKED"));

        assertThat(fields(answer, "$")).containsExactlyInAnyOrder("id", "status");
        WorkOrder saved = saved(answer);
        assertThat(saved.getVehicle().getId()).isEqualTo(car.getId());
        assertThat(saved.getCustomer().getId()).isEqualTo(owner.getId());
        assertThat(saved.getMechanic().getId()).isEqualTo(this.mechanic.getId());
        assertThat(saved.getStatus()).isEqualTo(BOOKED);
        assertThat(saved.getScheduledAt()).isEqualTo(inDays(4, 9));
        assertThat(saved.getReason()).isEqualTo("Чука напред лево");
        assertThat(saved.getMileageAtIntake()).isNull();
        assertThat(saved.getCompletedAt()).isNull();
        assertThat(saved.getCreatedBy().getId()).isEqualTo(adminUser().getId());

        assertThat(statusLog(saved)).containsExactly("— → BOOKED");
        assertThat(logLines(saved).getFirst().getChangedBy().getUsername()).isEqualTo(ADMIN);
        assertThat(logLines(saved).getFirst().getChangedAt()).isBetween(before.minusMillis(1), now().plusMillis(1));
    }

    @Test
    void withoutAMechanic_itIsUnassigned_andTheAdminCanBeChosen() throws Exception {
        assertThat(saved(book(car("WK 110"), inDays(4, 9)).andExpect(status().isOk())).getMechanic()).isNull();
        assertThat(saved(book(this.admin, car("WK 111"), inDays(4, 9), REASON, adminUser())
                .andExpect(status().isOk())).getMechanic().getId()).isEqualTo(adminUser().getId());
    }

    /** The form only sends the car, the time, the reason and the mechanic; nothing else can be slipped in. */
    @Test
    void aCustomerOrStatusInTheRequest_isIgnored() throws Exception {
        Customer owner = customer("Блаже", "Закажува", "071 200 001");
        Customer other = customer("Блаже", "Друг", "071 200 002");

        ResultActions answer = send(this.admin, post("/api/work-orders/bookings/add"),
                json("vehicleId", car("WK 112", owner).getId(), "scheduledAt", inDays(4, 9), "reason", REASON,
                        "customerId", other.getId(), "status", "COMPLETED")).andExpect(status().isOk());

        assertThat(saved(answer).getCustomer().getId()).isEqualTo(owner.getId());
        assertThat(saved(answer).getStatus()).isEqualTo(BOOKED);
    }

    @Test
    void differentCars_canBeBookedForTheSameTime() throws Exception {
        for (String plate : new String[]{"WK 120", "WK 121", "WK 122"}) {
            book(car(plate), inDays(4, 9)).andExpect(status().isOk());
        }
    }

    @Test
    void theSameCar_canHaveSeveralBookings_butNotTwoAtTheSameTime() throws Exception {
        Vehicle car = car("WK 130");
        WorkOrder first = saved(book(car, inDays(4, 9)).andExpect(status().isOk()));
        book(car, inDays(22, 9)).andExpect(status().isOk());
        book(car, inDays(4, 9).plusMinutes(1)).andExpect(status().isOk());

        book(car, inDays(4, 9))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_ALREADY_BOOKED"))
                .andExpect(jsonPath("$.fieldErrors.scheduledAt").value("Возилото WK 130 веќе има термин на %s (%s)."
                        .formatted(written(inDays(4, 9)), REASON)))
                .andExpect(jsonPath("$.details.vehicleId").value(car.getId()))
                .andExpect(jsonPath("$.details.plate").value("WK 130"))
                .andExpect(jsonPath("$.details.workOrderId").value(first.getId()))
                .andExpect(jsonPath("$.details.scheduledAt").value(sent(inDays(4, 9))));

        assertThat(this.workOrderRepository.countByVehicle(car)).isEqualTo(3);
    }

    /** Only a booking that is still Закажан holds its time: a cancelled one doesn't, nor one whose car came early. */
    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"CANCELLED", "OPEN"})
    void aBookingThatEnded_freesItsTime(WorkOrderStatus end) throws Exception {
        Vehicle car = car("WK 140 " + end.ordinal());
        WorkOrder ended = booking(car, inDays(4, 9));
        book(car, inDays(4, 9)).andExpect(status().isConflict());
        move(this.admin, ended, BOOKED, end).andExpect(status().isOk());

        book(car, inDays(4, 9)).andExpect(status().isOk());
    }

    @Test
    void aTimeThatHasPassed_isRefused_underTheTime_andNothingIsSaved() throws Exception {
        Vehicle car = car("WK 150");

        book(car, inDays(-1, 9))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BOOKING_TIME_PASSED"))
                .andExpect(jsonPath("$.fieldErrors.scheduledAt")
                        .value("Терминот %s веќе помина. Изберете друго време.".formatted(written(inDays(-1, 9)))))
                .andExpect(jsonPath("$.details.scheduledAt").value(sent(inDays(-1, 9))));

        assertThat(this.workOrderRepository.countByVehicle(car)).isZero();
        book(car, inDays(730, 9)).andExpect(status().isOk());
    }

    @Test
    void anInactiveVehicle_orAnInactiveCustomersCar_isRefused_untilItIsReactivated() throws Exception {
        Customer owner = customer("Блаже", "Неактивен", "071 200 003");
        Vehicle car = car("WK 160", owner);
        act("vehicles", car, "deactivate").andExpect(status().isOk());
        act("customers", owner, "deactivate").andExpect(status().isOk());

        book(car, inDays(4, 9)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors.vehicleId")
                        .value("Возилото WK 160 е неактивно. Прво активирајте го повторно."));
        act("vehicles", car, "reactivate").andExpect(status().isOk());
        book(car, inDays(4, 9)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors.vehicleId")
                        .value("Клиентот Блаже Неактивен е неактивен. Прво активирајте го повторно."));
        assertThat(this.workOrderRepository.countByVehicle(car)).isZero();

        act("customers", owner, "reactivate").andExpect(status().isOk());
        book(car, inDays(4, 9)).andExpect(status().isOk());
    }

    @Test
    void aDeactivatedMechanic_orAnUnknownPersonOrVehicle_isRefused_andNothingIsSaved() throws Exception {
        Vehicle car = car("WK 170");
        User left = createMechanic("wk.left", "Замина Закажан", PASSWORD);
        act("users", left, "deactivate").andExpect(status().isOk());

        book(this.admin, car, inDays(4, 9), REASON, left)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MECHANIC_INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors.mechanicId")
                        .value("Механичарот Замина Закажан е деактивиран. Изберете друг механичар."));
        send(this.admin, post("/api/work-orders/bookings/add"), json("vehicleId", car.getId(),
                "scheduledAt", inDays(4, 9), "reason", REASON, "mechanicId", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        send(this.admin, post("/api/work-orders/bookings/add"), json("vehicleId", 999999,
                "scheduledAt", inDays(4, 9), "reason", REASON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("VEHICLE_NOT_FOUND"));

        assertThat(this.workOrderRepository.countByVehicle(car)).isZero();
    }

    /** The car is here for its brakes today and books its tyres; and a booked car can still come in on its own. */
    @Test
    void aBookingAndAJobInTheShop_forTheSameCar_doNotStopEachOther() throws Exception {
        Vehicle car = car("WK 180");
        workOrder(car, IN_PROGRESS);
        book(car, inDays(4, 9)).andExpect(status().isOk());

        Vehicle booked = car("WK 181");
        WorkOrder booking = booking(booked, inDays(4, 9));
        send(this.admin, post("/api/work-orders/add"), json("vehicleId", booked.getId(), "reason", "Не пали"))
                .andExpect(status().isOk());
        assertThat(reload(booking).getStatus()).isEqualTo(BOOKED);
    }

    @Test
    void theReason_isRequired_andHasAtMost500Characters_whenBookingAndWhenEditing() throws Exception {
        Vehicle car = car("WK 190");
        WorkOrder booking = booking(car, inDays(4, 9));

        for (String empty : new String[]{null, "", "   "}) {
            for (ResultActions refusal : List.of(book(this.admin, car, inDays(5, 9), empty, null),
                    editBooking(this.admin, booking, inDays(5, 9), empty))) {
                refusal.andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                        .andExpect(jsonPath("$.fieldErrors.reason").value("Внесете причина за доаѓањето."));
            }
        }
        for (ResultActions refusal : List.of(book(this.admin, car, inDays(5, 9), "ч".repeat(501), null),
                editBooking(this.admin, booking, inDays(5, 9), "ч".repeat(501)))) {
            refusal.andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.reason").value("Причината може да има најмногу 500 знаци."));
        }
        assertThat(this.workOrderRepository.countByVehicle(car)).isEqualTo(1);
        assertThat(reload(booking).getReason()).isEqualTo(REASON);

        book(this.admin, car, inDays(5, 9), "ч".repeat(500), null).andExpect(status().isOk());
        editBooking(this.admin, booking, inDays(4, 9), "ч".repeat(500)).andExpect(status().isOk());
    }

    @Test
    void aRequestWithoutAVehicleOrATime_orThatCanNotBeRead_isRefused() throws Exception {
        Vehicle car = car("WK 200");
        WorkOrder booking = booking(car, inDays(4, 9));

        send(this.admin, post("/api/work-orders/bookings/add"), json("reason", REASON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.vehicleId").value("Изберете возило."))
                .andExpect(jsonPath("$.fieldErrors.scheduledAt").value("Внесете датум и време."));
        editBooking(this.admin, booking, null, REASON)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.scheduledAt").value("Внесете датум и време."));

        for (String time : new String[]{"28.12.2026 09:00", "2026-12-28", "2026-13-01T09:00", "2027-02-30T09:00",
                "2026-12-28T25:00", "утре"}) {
            send(this.admin, post("/api/work-orders/bookings/add"),
                    json("vehicleId", car.getId(), "scheduledAt", time, "reason", REASON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
            send(this.admin, put("/api/work-orders/bookings/edit/" + booking.getId()),
                    json("scheduledAt", time, "reason", REASON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
        assertThat(this.workOrderRepository.countByVehicle(car)).isEqualTo(1);
    }

    @Test
    void theEdit_changesTheTimeAndTheReason_answersWithTheWholePage_andWritesNothingInTheLog() throws Exception {
        WorkOrder booking = booking(car("WK 300"), inDays(4, 9), this.mechanic);
        Instant before = now();

        ResultActions page = editBooking(this.admin, booking, inDays(6, 14), "  Зимски гуми ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(booking.getId()))
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.scheduledAt").value(sent(inDays(6, 14))))
                .andExpect(jsonPath("$.reason").value("Зимски гуми"))
                .andExpect(jsonPath("$.mechanic.name").value("Механичар Закажан"));

        assertThat(fields(page, "$")).isEqualTo(fields(open(this.admin, booking), "$"));
        WorkOrder saved = reload(booking);
        assertThat(saved.getScheduledAt()).isEqualTo(inDays(6, 14));
        assertThat(saved.getChangedAt()).isAfterOrEqualTo(before.minusMillis(1));
        assertThat(statusLog(booking)).containsExactly("— → BOOKED");
    }

    /** The mechanic has a picker of their own, and the car can't be swapped for another. */
    @Test
    void anotherCarOrMechanicInTheEdit_isIgnored() throws Exception {
        WorkOrder booking = booking(car("WK 310"), inDays(4, 9), this.mechanic);

        send(this.admin, put("/api/work-orders/bookings/edit/" + booking.getId()),
                json("scheduledAt", inDays(4, 9), "reason", REASON, "mechanicId", null, "vehicleId",
                        car("WK 311").getId(), "status", "OPEN")).andExpect(status().isOk());

        open(this.admin, booking)
                .andExpect(jsonPath("$.vehicle.plate").value("WK 310"))
                .andExpect(jsonPath("$.mechanic.id").value(this.mechanic.getId()))
                .andExpect(jsonPath("$.status").value("BOOKED"));
    }

    @Test
    void theEdit_toATimeThatHasPassed_orOfTheSameCarsOtherBooking_isRefused_andChangesNothing() throws Exception {
        Vehicle car = car("WK 320");
        WorkOrder booking = booking(car, inDays(4, 9));
        WorkOrder other = booking(car, inDays(5, 9));
        booking(car("WK 321"), inDays(6, 9));

        editBooking(this.admin, booking, inDays(-1, 9), "Не пали")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BOOKING_TIME_PASSED"))
                .andExpect(jsonPath("$.fieldErrors.scheduledAt").isNotEmpty());
        editBooking(this.admin, booking, inDays(5, 9), "Не пали")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_ALREADY_BOOKED"))
                .andExpect(jsonPath("$.details.workOrderId").value(other.getId()));
        assertThat(reload(booking).getScheduledAt()).isEqualTo(inDays(4, 9));
        assertThat(reload(booking).getReason()).isEqualTo(REASON);

        editBooking(this.admin, booking, inDays(6, 9), REASON).andExpect(status().isOk());
    }

    /** Yesterday's booking that nobody has marked yet: its reason can be corrected while its time stays. */
    @Test
    void theEdit_ofABookingWhoseTimeHasPassed_checksOnlyANewTime() throws Exception {
        WorkOrder booking = booking(car("WK 330"), inDays(-1, 9));

        editBooking(this.admin, booking, inDays(-1, 9), "Зимски гуми").andExpect(status().isOk())
                .andExpect(jsonPath("$.reason").value("Зимски гуми"));
        editBooking(this.admin, booking, inDays(-1, 10), "Не пали").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BOOKING_TIME_PASSED"));
        assertThat(reload(booking).getReason()).isEqualTo("Зимски гуми");

        editBooking(this.admin, booking, inDays(2, 9), "Зимски гуми").andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"OPEN, Отворен", "CANCELLED, Откажан", "NO_SHOW, Не се појави"})
    void theEdit_afterTheBookingEnded_isRefused_sayingTheStatusNow(WorkOrderStatus end, String name) throws Exception {
        WorkOrder booking = booking(car("WK 340 " + end.ordinal()), inDays(-1, 9));
        move(this.admin, booking, BOOKED, end).andExpect(status().isOk());

        editBooking(this.admin, booking, inDays(4, 9), "Не пали")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKING_READ_ONLY"))
                .andExpect(jsonPath("$.message")
                        .value("Терминот веќе не може да се менува: статусот сега е „" + name + "“."))
                .andExpect(jsonPath("$.details.workOrderId").value(booking.getId()))
                .andExpect(jsonPath("$.details.status").value(end.name()));

        assertThat(reload(booking).getScheduledAt()).isEqualTo(inDays(-1, 9));
        assertThat(reload(booking).getReason()).isEqualTo(REASON);
    }

    @Test
    void theMechanic_canBeSet_changedAndTakenOff_andTheBookingStaysBooked() throws Exception {
        WorkOrder booking = booking(car("WK 350"), inDays(4, 9));
        User left = createMechanic("wk.left", "Замина Закажан", PASSWORD);
        act("users", left, "deactivate").andExpect(status().isOk());

        assign(this.admin, booking, this.mechanic).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.mechanic.name").value("Механичар Закажан"));
        assign(this.admin, booking, left).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MECHANIC_INACTIVE"));
        assign(this.admin, booking, adminUser()).andExpect(status().isOk())
                .andExpect(jsonPath("$.mechanic.id").value(adminUser().getId()));
        assign(this.admin, booking, null).andExpect(status().isOk()).andExpect(jsonPath("$.mechanic").isEmpty());

        assertThat(reload(booking).getStatus()).isEqualTo(BOOKED);
        assertThat(statusLog(booking)).containsExactly("— → BOOKED");
    }

    /** The car comes two days early. From then on it's a job like any other, through to the end. */
    @Test
    void aBookingThatArrives_isOpen_keepsItsReasonMechanicAndTime_andGoesOnAsAJob() throws Exception {
        WorkOrder booking = booking(car("WK 400"), inDays(2, 9), this.mechanic);

        ResultActions answer = move(this.admin, booking, BOOKED, OPEN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"));

        assertThat(fields(answer, "$")).containsExactlyInAnyOrder("id", "status", "completedAt");
        open(this.admin, booking)
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.reason").value(REASON))
                .andExpect(jsonPath("$.mechanic.id").value(this.mechanic.getId()))
                .andExpect(jsonPath("$.scheduledAt").value(sent(inDays(2, 9))));

        move(this.mechanicSession, booking, OPEN, IN_PROGRESS).andExpect(status().isOk());
        edit(this.mechanicSession, booking, form(0, 152300, "Сменети плочки", null)).andExpect(status().isOk());
        move(this.mechanicSession, booking, IN_PROGRESS, COMPLETED).andExpect(status().isOk());
        assertThat(reload(booking).getScheduledAt()).isEqualTo(inDays(2, 9));
        assertThat(statusLog(booking)).containsExactly("— → BOOKED", "BOOKED → OPEN", "OPEN → IN_PROGRESS",
                "IN_PROGRESS → COMPLETED");
    }

    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"OPEN", "IN_PROGRESS", "WAITING_FOR_PARTS"})
    void arrived_whileTheCarIsInTheShop_isRefused_namingItsJob_untilThatIsFinished(WorkOrderStatus status)
            throws Exception {
        Vehicle car = car("WK 410 " + status.ordinal());
        WorkOrder job = workOrder(car, status, null, daysAgo(2));
        WorkOrder booking = booking(car, inDays(2, 9));

        ResultActions refusal = move(this.admin, booking, BOOKED, OPEN)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_ALREADY_IN_SHOP"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(jsonPath("$.details.workOrderId").value(job.getId()))
                .andExpect(jsonPath("$.details.status").value(status.name()));
        assertThat(message(refusal)).startsWith("Возилото " + car.getPlate() + " е веќе во сервисот: налог од "
                + day(daysAgo(2)));
        assertThat(reload(booking).getStatus()).isEqualTo(BOOKED);
        assertThat(statusLog(booking)).containsExactly("— → BOOKED");

        move(this.admin, job, status, CANCELLED).andExpect(status().isOk());
        move(this.admin, booking, BOOKED, OPEN).andExpect(status().isOk());
    }

    @Test
    void arrived_isAllowed_whileTheCarHasOnlyFinishedVisits_andOtherBookings() throws Exception {
        Vehicle car = car("WK 420");
        for (WorkOrderStatus status : new WorkOrderStatus[]{COMPLETED, CANCELLED, NO_SHOW}) {
            workOrder(car, status, null, daysAgo(20));
        }
        WorkOrder other = booking(car, inDays(9, 9));

        move(this.admin, booking(car, inDays(2, 9)), BOOKED, OPEN).andExpect(status().isOk());

        assertThat(reload(other).getStatus()).isEqualTo(BOOKED);
    }

    /** The booking was made before the last visit, so the order of the records says nothing. */
    @Test
    void theLastRecordedMileage_ofABookedCar_isFromTheVisitBeforeItArrived() throws Exception {
        Vehicle car = car("WK 430");
        WorkOrder booking = booking(car, inDays(-1, 9));
        WorkOrder lastVisit = workOrder(car, COMPLETED, null, daysAgo(5));
        lastVisit.setMileageAtIntake(152_300);
        this.workOrderRepository.save(lastVisit);

        move(this.admin, booking, BOOKED, OPEN).andExpect(status().isOk());

        open(this.admin, booking).andExpect(jsonPath("$.lastRecordedMileage").value(152_300));
    }

    @Test
    void aNoShow_isRefused_beforeTheDropOffTime_whileArrivedAndCancelledAreNot() throws Exception {
        WorkOrder booking = booking(car("WK 440"), inDays(2, 9));

        move(this.admin, booking, BOOKED, NO_SHOW)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_SHOW_TOO_EARLY"))
                .andExpect(jsonPath("$.message").value(("Терминот е на %s, па „Не се појави“ може да се означи дури "
                        + "тогаш. Ако клиентот откажал, откажете го терминот.").formatted(written(inDays(2, 9)))))
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(jsonPath("$.details.workOrderId").value(booking.getId()))
                .andExpect(jsonPath("$.details.scheduledAt").value(sent(inDays(2, 9))));
        assertThat(reload(booking).getStatus()).isEqualTo(BOOKED);

        move(this.admin, booking, BOOKED, CANCELLED).andExpect(status().isOk());
        move(this.admin, booking(car("WK 441"), inDays(2, 9)), BOOKED, OPEN).andExpect(status().isOk());
        move(this.admin, booking(car("WK 442"), inDays(-1, 9)), BOOKED, NO_SHOW).andExpect(status().isOk());
    }

    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"CANCELLED", "NO_SHOW"})
    void cancelledAndNoShow_areFinal(WorkOrderStatus end) throws Exception {
        WorkOrder booking = booking(car("WK 450 " + end.ordinal()), inDays(-1, 9), this.mechanic);
        move(this.admin, booking, BOOKED, end).andExpect(status().isOk());

        for (WorkOrderStatus to : WorkOrderStatus.values()) {
            move(this.admin, booking, end, to).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("STATUS_MOVE_NOT_ALLOWED"));
        }
        assign(this.admin, booking, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_READ_ONLY"));
        edit(this.admin, booking, form(0, null, "Сменети плочки", null)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_READ_ONLY"));

        assertThat(reload(booking).getStatus()).isEqualTo(end);
        assertThat(reload(booking).getMechanic().getId()).isEqualTo(this.mechanic.getId());
        assertThat(statusLog(booking)).containsExactly("— → BOOKED", "BOOKED → " + end);
    }

    /** The admin has the page open in two windows: cancelled in one, „Пристигна“ in the other. */
    @Test
    void aMoveFromAnOutdatedPage_isRefused_withTheStatusNow() throws Exception {
        WorkOrder booking = booking(car("WK 460"), inDays(-1, 9));
        move(this.admin, booking, BOOKED, CANCELLED).andExpect(status().isOk());

        for (WorkOrderStatus to : new WorkOrderStatus[]{OPEN, CANCELLED, NO_SHOW}) {
            move(this.admin, booking, BOOKED, to)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("WORK_ORDER_STATUS_CHANGED"))
                    .andExpect(jsonPath("$.details.status").value("CANCELLED"));
        }
        assertThat(statusLog(booking)).containsExactly("— → BOOKED", "BOOKED → CANCELLED");
    }

    @Test
    void aMechanic_canOpenTheirBooking_withTheCustomersNameAndPhone_butNotChangeIt() throws Exception {
        WorkOrder booking = booking(car("WK 500"), inDays(-1, 9), this.mechanic);
        MockHttpSession otherSession = logInAsMechanic("wk.other", "Друг Закажан");

        open(this.mechanicSession, booking)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.scheduledAt").value(sent(inDays(-1, 9))))
                .andExpect(jsonPath("$.customer.lastName").value("Возач"))
                .andExpect(jsonPath("$.customer.phone").value("+38971200000"));

        for (WorkOrderStatus to : new WorkOrderStatus[]{OPEN, CANCELLED, NO_SHOW}) {
            move(this.mechanicSession, booking, BOOKED, to).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("STATUS_MOVE_ADMIN_ONLY"));
        }
        editBooking(this.mechanicSession, booking, inDays(4, 9), "Не пали").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        assign(this.mechanicSession, booking, null).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        edit(this.mechanicSession, booking, form(0, 152300, "Сменети плочки", null)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_READ_ONLY"));
        open(otherSession, booking).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_NOT_ASSIGNED_TO_YOU"));

        WorkOrder now = reload(booking);
        assertThat(now.getStatus()).isEqualTo(BOOKED);
        assertThat(now.getScheduledAt()).isEqualTo(inDays(-1, 9));
        assertThat(now.getMechanic().getId()).isEqualTo(this.mechanic.getId());
        assertThat(now.getWorkDone()).isNull();
    }

    private ResultActions book(Vehicle car, LocalDateTime scheduledAt) throws Exception {
        return book(this.admin, car, scheduledAt, REASON, null);
    }

    /** The time as JSON has it, always with seconds: "2026-12-28T09:00:00". */
    private static String sent(LocalDateTime time) {
        return time + ":00";
    }

    private Vehicle car(String plate) {
        return car(plate, customer("Блаже", "Возач", "071 200 000"));
    }

    private Vehicle car(String plate, Customer owner) {
        return vehicle(plate, "Opel", "Astra", 2010, owner);
    }
}
