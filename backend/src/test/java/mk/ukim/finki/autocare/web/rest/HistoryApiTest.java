package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The admin's service history of the whole shop: which jobs it has, what a row shows, each filter alone and all of them
 * together, the orders it can be sorted in, and the people its mechanic filter offers. Who may see it is in
 * {@code WorkOrderAccessApiTest}.
 * <p>
 * All tests share one database, so each one here narrows the list by its own plates ("WN10" finds WN 100 to WN 109),
 * its own mechanic or make, or by days in 2012 and 2013, when no other test completes anything. Phones in this class
 * start with 0718; plates with WN.
 */
class HistoryApiTest extends WorkOrderApiTestSupport {

    private User mechanic;

    @BeforeEach
    void givenAMechanic() {
        this.mechanic = createMechanic("wn.mechanic", "Механичар Историски", PASSWORD);
    }

    @Test
    void theHistory_isEveryCompletedJob_whicheverCarAndWhoeverDidIt_theLastCompletedFirst() throws Exception {
        WorkOrder oldest = completed(car("WN 100"), this.mechanic, daysAgo(400));
        WorkOrder newest = completed(car("WN 101"), adminUser(), daysAgo(1));
        WorkOrder middle = completed(car("WN 100"), this.mechanic, daysAgo(5));
        for (WorkOrderStatus status : WorkOrderStatus.values()) {
            if (status != COMPLETED) {
                workOrder(car("WN 102"), status, this.mechanic);
            }
        }

        search("WN10").andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains(ids(newest, middle, oldest))))
                .andExpect(jsonPath("$.page.totalElements").value(3));
        history().andExpect(status().isOk()).andExpect(jsonPath("$.content").isNotEmpty());
    }

    /** Its completion date stays the first one, so a correction doesn't bring an old job to the top. */
    @Test
    void aReopenedJob_isNotInTheHistory_andComesBackInItsOldPlace_unlessItIsCancelled() throws Exception {
        WorkOrder old = completed(car("WN 110"), this.mechanic, Instant.parse("2025-12-03T09:15:00Z"));
        WorkOrder recent = completed(car("WN 111"), this.mechanic, Instant.parse("2025-12-20T09:15:00Z"));

        move(this.admin, old, COMPLETED, IN_PROGRESS).andExpect(status().isOk());
        search("WN11").andExpect(jsonPath("$.content[*].id", contains(ids(recent))));

        move(this.admin, old, IN_PROGRESS, COMPLETED).andExpect(status().isOk());
        search("WN11").andExpect(jsonPath("$.content[*].id", contains(ids(recent, old))))
                .andExpect(jsonPath("$.content[1].completedAt").value("2025-12-03T09:15:00Z"));

        move(this.admin, old, COMPLETED, IN_PROGRESS).andExpect(status().isOk());
        move(this.admin, old, IN_PROGRESS, CANCELLED).andExpect(status().isOk());
        search("WN11").andExpect(jsonPath("$.content[*].id", contains(ids(recent))));
    }

    @Test
    void aJobThatIsCompletedNow_isOnTop() throws Exception {
        WorkOrder earlier = completed(car("WN 120"), this.mechanic, daysAgo(2));
        WorkOrder job = workOrder(car("WN 121"), IN_PROGRESS, this.mechanic);
        edit(this.admin, job, form(0, 152300, "Сменето масло", null)).andExpect(status().isOk());

        move(this.admin, job, IN_PROGRESS, COMPLETED).andExpect(status().isOk());

        search("WN12").andExpect(jsonPath("$.content[*].id", contains(ids(job, earlier))));
    }

    @Test
    void aRow_showsTheDateTheCarTheCustomersNameTheMechanicTheReasonAndTheWorkDone_andNothingElse() throws Exception {
        WorkOrder job = completed(car("WN 130"), this.mechanic, Instant.parse("2026-05-12T14:30:00Z"));
        job.setReason("Чука одзади на нерамен пат");
        job.setWorkDone("Сменети задни амортизери");
        job.setInternalNotes("Делот е половен");
        job.setMileageAtIntake(152300);
        this.workOrderRepository.save(job);
        usedPart(job, "Амортизер заден", "2");

        ResultActions history = search("WN130")
                .andExpect(jsonPath("$.content[0].id").value(job.getId()))
                .andExpect(jsonPath("$.content[0].completedAt").value("2026-05-12T14:30:00Z"))
                .andExpect(jsonPath("$.content[0].plate").value("WN 130"))
                .andExpect(jsonPath("$.content[0].make").value("Opel"))
                .andExpect(jsonPath("$.content[0].model").value("Astra"))
                .andExpect(jsonPath("$.content[0].customer.firstName").value("Нада"))
                .andExpect(jsonPath("$.content[0].customer.lastName").value("Архивска"))
                .andExpect(jsonPath("$.content[0].mechanic.id").value(this.mechanic.getId()))
                .andExpect(jsonPath("$.content[0].mechanic.name").value("Механичар Историски"))
                .andExpect(jsonPath("$.content[0].reason").value("Чука одзади на нерамен пат"))
                .andExpect(jsonPath("$.content[0].workDone").value("Сменети задни амортизери"));

        assertThat(fields(history, "$.content[0]")).containsExactlyInAnyOrder("id", "completedAt", "plate", "make",
                "model", "customer", "mechanic", "reason", "workDone");
        assertThat(fields(history, "$.content[0].customer")).as("without the phone")
                .containsExactlyInAnyOrder("firstName", "lastName");
        assertThat(fields(history, "$.content[0].mechanic")).containsExactlyInAnyOrder("id", "name");
    }

    @Test
    void afterTheCarIsSold_theRowStillHasTheCustomerTheWorkWasDoneFor() throws Exception {
        Vehicle car = car("WN 140");
        completed(car, this.mechanic, daysAgo(100));
        changeOwner(car, customer("Купувач", "Архивски", "071 800 002")).andExpect(status().isOk());

        search("WN140").andExpect(jsonPath("$.content[*].customer.firstName", contains("Нада")));
    }

    @Test
    void aJobStaysInTheHistory_whenItsCarItsCustomerAndItsMechanicAreDeactivated() throws Exception {
        User left = createMechanic("wn.left", "Замина Историски", PASSWORD);
        Vehicle car = vehicle("WN 150", "Opel", "Astra", 2010, customer("Неактивен", "Архивски", "071 800 003"));
        WorkOrder job = completed(car, left, daysAgo(200));
        act("users", left, "deactivate").andExpect(status().isOk());
        act("vehicles", car, "deactivate").andExpect(status().isOk());
        act("customers", car.getOwner(), "deactivate").andExpect(status().isOk());

        search("WN150").andExpect(jsonPath("$.content[*].id", contains(ids(job))))
                .andExpect(jsonPath("$.content[0].customer.firstName").value("Неактивен"))
                .andExpect(jsonPath("$.content[0].mechanic.name").value("Замина Историски"));
    }

    /** In the winter a day in the shop runs from 23:00 to 23:00 UTC. */
    @Test
    void theDates_areBothIncluded_andOneOfThemAloneIsEnough() throws Exception {
        WorkOrder dayBefore = completed(car("WN 160"), this.mechanic, Instant.parse("2012-03-09T22:59:59.999Z"));
        WorkOrder firstDay = completed(car("WN 161"), this.mechanic, Instant.parse("2012-03-09T23:00:00Z"));
        WorkOrder between = completed(car("WN 162"), this.mechanic, Instant.parse("2012-03-11T10:00:00Z"));
        WorkOrder lastDay = completed(car("WN 163"), this.mechanic, Instant.parse("2012-03-12T22:59:59.999Z"));
        WorkOrder dayAfter = completed(car("WN 164"), this.mechanic, Instant.parse("2012-03-12T23:00:00Z"));

        history("from", "2012-03-10", "to", "2012-03-12")
                .andExpect(jsonPath("$.content[*].id", contains(ids(lastDay, between, firstDay))));
        history("from", "2012-03-10", "to", "2012-03-10")
                .andExpect(jsonPath("$.content[*].id", contains(ids(firstDay))));
        history("from", "2012-03-10", "search", "WN16")
                .andExpect(jsonPath("$.content[*].id", contains(ids(dayAfter, lastDay, between, firstDay))));
        history("to", "2012-03-12", "search", "WN16")
                .andExpect(jsonPath("$.content[*].id", contains(ids(lastDay, between, firstDay, dayBefore))));
        history("from", "2012-03-12", "to", "2012-03-10").andExpect(status().isOk())
                .andExpect(jsonPath("$.content", empty()));
    }

    /** 25.03.2012 had 23 hours in the shop and 28.10.2012 had 25. */
    @Test
    void theDates_goByTheShopsClock_alsoOnTheDaysItIsChanged() throws Exception {
        completed(car("WN 170"), this.mechanic, Instant.parse("2012-03-24T22:59:59.999Z"));
        WorkOrder springStart = completed(car("WN 171"), this.mechanic, Instant.parse("2012-03-24T23:00:00Z"));
        WorkOrder springEnd = completed(car("WN 172"), this.mechanic, Instant.parse("2012-03-25T21:59:59.999Z"));
        completed(car("WN 173"), this.mechanic, Instant.parse("2012-03-25T22:00:00Z"));
        completed(car("WN 174"), this.mechanic, Instant.parse("2012-10-27T21:59:59.999Z"));
        WorkOrder autumnStart = completed(car("WN 175"), this.mechanic, Instant.parse("2012-10-27T22:00:00Z"));
        WorkOrder autumnEnd = completed(car("WN 176"), this.mechanic, Instant.parse("2012-10-28T22:59:59.999Z"));
        completed(car("WN 177"), this.mechanic, Instant.parse("2012-10-28T23:00:00Z"));

        history("from", "2012-03-25", "to", "2012-03-25")
                .andExpect(jsonPath("$.content[*].id", contains(ids(springEnd, springStart))));
        history("from", "2012-10-28", "to", "2012-10-28")
                .andExpect(jsonPath("$.content[*].id", contains(ids(autumnEnd, autumnStart))));
    }

    /** Unlike on the board, someone who left is offered in the filter, and their jobs are found with it. */
    @Test
    void theMechanicFilter_hasTheJobsOfOnePerson_theAdminAndSomeoneWhoLeftIncluded() throws Exception {
        User left = createMechanic("wn.filterleft", "Филтер Историски", PASSWORD);
        WorkOrder first = completed(car("WN 180"), left, daysAgo(20));
        WorkOrder second = completed(car("WN 181"), left, daysAgo(10));
        completed(car("WN 182"), this.mechanic, daysAgo(15));
        WorkOrder admins = completed(car("WN 183"), adminUser(), daysAgo(5));
        act("users", left, "deactivate").andExpect(status().isOk());

        history("mechanicId", left.getId()).andExpect(jsonPath("$.content[*].id", contains(ids(second, first))));
        history("mechanicId", adminUser().getId(), "search", "WN18")
                .andExpect(jsonPath("$.content[*].id", contains(ids(admins))));
        history("mechanicId", 999999).andExpect(status().isOk()).andExpect(jsonPath("$.content", empty()));
    }

    @Test
    void theMakeFilter_goesByTheMakeTheCarHasNow() throws Exception {
        Make make = make("Историска Марка");
        Vehicle car = vehicle("WN 190", "Историска Марка", "Прв", 2010, owner());
        WorkOrder job = completed(car, this.mechanic, daysAgo(20));
        Vehicle corrected = car("WN 191");
        WorkOrder correctedJob = completed(corrected, this.mechanic, daysAgo(10));
        history("makeId", make.getId()).andExpect(jsonPath("$.content[*].id", contains(ids(job))));

        corrected.setMake(make);
        this.vehicleRepository.save(corrected);

        history("makeId", make.getId())
                .andExpect(jsonPath("$.content[*].id", contains(ids(correctedJob, job))))
                .andExpect(jsonPath("$.content[*].make", contains("Историска Марка", "Историска Марка")));
        history("makeId", make("Opel").getId(), "search", "WN19").andExpect(jsonPath("$.content", empty()));
        history("makeId", 999999).andExpect(status().isOk()).andExpect(jsonPath("$.content", empty()));
    }

    @Test
    void everyWord_isLookedForOnItsOwn_inThePlateTheReasonTheWorkDoneOrAPart_inAnyOrder() throws Exception {
        WorkOrder inTheWorkDone = job("WN 200", "Чука при кочење", "Сменети предни плочки и дискови");
        WorkOrder inTheReason = job("WN 201", "Плочки и дискови на проверка", "Проверено, во ред е");
        WorkOrder inTheParts = job("WN 202", "Слабо кочи", "Завршено", "Дискови предни", "Комплет плочки");
        WorkOrder oneInEach = job("WN 203", "Чкрипат плочките", "Завршено", "Дискови предни");
        WorkOrder onlyOneWord = job("WN 204", "Чкрипи", "Сменети задни плочки");
        job("WN 205", "Не пали", "Сменет акумулатор", "Акумулатор 60Ah");

        for (String text : new String[]{"WN20 плочки дискови", "дискови WN20 плочки",
                "  плочки\u00A0 дискови   wn20 "}) {
            search(text).andExpect(jsonPath("$.content[*].id",
                    containsInAnyOrder(ids(inTheWorkDone, inTheReason, inTheParts, oneInEach))));
        }
        search("WN20 плочки").andExpect(jsonPath("$.content[*].id",
                containsInAnyOrder(ids(inTheWorkDone, inTheReason, inTheParts, oneInEach, onlyOneWord))));
        search("WN200 плочки").andExpect(jsonPath("$.content[*].id", contains(ids(inTheWorkDone))));
        search("WN20 плочки акумулатор").andExpect(status().isOk()).andExpect(jsonPath("$.content", empty()));
    }

    @Test
    void partOfAWord_isEnough_andUpperAndLowerCaseAreTheSame() throws Exception {
        WorkOrder job = job("WN 210", "Чука при КОЧЕЊЕ", "Сменето масло", "Масло 5W-30 (литри)");

        for (String text : new String[]{"кочење", "КОЧЕ", "очењ", "МАСЛО", "сменето", "5w-30", "ЛИТРИ)", "wn210"}) {
            search("WN21 " + text).andExpect(jsonPath("$.content[*].id", contains(ids(job))));
        }
    }

    @Test
    void aJobWithSeveralMatchingParts_comesOnce() throws Exception {
        WorkOrder job = job("WN 220", "Плочки", "Сменети плочки", "Плочки предни", "Плочки задни", "Сензор за плочки");

        search("WN22 плочки").andExpect(jsonPath("$.content[*].id", contains(ids(job))))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    /** The word is found once it's in the reason, so the search before that could have failed. */
    @Test
    void theNotesTheCustomerTheCarAndTheMechanic_areNotSearched() throws Exception {
        Vehicle car = vehicle("WN 230", "Zastava", "Florida", 1998, owner());
        car.setNotes("Скриенвозило");
        this.vehicleRepository.save(car);
        WorkOrder job = completed(car, this.mechanic, daysAgo(3));
        job.setInternalNotes("Скриенаналог");
        job = this.workOrderRepository.save(job);
        String[] words = {"Скриенаналог", "Скриенвозило", "Zastava", "Florida", "Нада", "Архивска", "71800001",
                "Механичар", "Историски"};
        for (String word : words) {
            search("WN230 " + word).andExpect(status().isOk()).andExpect(jsonPath("$.content", empty()));
        }

        job.setReason(String.join(" ", words));
        this.workOrderRepository.save(job);

        for (String word : words) {
            search("WN230 " + word).andExpect(jsonPath("$.content[*].id", contains(ids(job))));
        }
    }

    @Test
    void percentUnderscoreAndOtherSigns_areMatchedAsTyped() throws Exception {
        job("WN 240", "Не пали", "Полнет акумулатор 500");
        WorkOrder percent = job("WN 241", "Акумулаторот е на 50%", "Полнет");
        WorkOrder underscore = job("WN 242", "Не пали", "Код P0_300");
        WorkOrder exclamation = job("WN 243", "Не пали", "Проверено", "Осигурувач 10A!");
        WorkOrder quoteAndSlash = job("WN 244", "Пишува 'ABS' и \\", "Проверено");

        search("WN24 %").andExpect(jsonPath("$.content[*].id", contains(ids(percent))));
        search("WN24 50%").andExpect(jsonPath("$.content[*].id", contains(ids(percent))));
        search("WN24 _").andExpect(jsonPath("$.content[*].id", contains(ids(underscore))));
        search("WN24 p0_3").andExpect(jsonPath("$.content[*].id", contains(ids(underscore))));
        search("WN24 !").andExpect(jsonPath("$.content[*].id", contains(ids(exclamation))));
        search("WN24 'abs'").andExpect(jsonPath("$.content[*].id", contains(ids(quoteAndSlash))));
        search("WN24 \\").andExpect(jsonPath("$.content[*].id", contains(ids(quoteAndSlash))));
        search("WN_24").andExpect(status().isOk()).andExpect(jsonPath("$.content", empty()));
    }

    /** "WN 250 AB" is three words, and "AB" is in the ABS of the other car's job too. */
    @Test
    void aPlate_isFoundWithoutItsSpacesAndDashes_andTypedWithSpacesItIsSeveralWords() throws Exception {
        WorkOrder job = job("WN 250 AB", "Не пали", "Сменет акумулатор");
        WorkOrder otherCarsAbs = job("WN 250 BT", "Свети ABS", "Сменет сензор");
        job("WN 251 BT", "Свети ABS", "Сменет сензор");

        for (String text : new String[]{"WN250AB", "wn-250-ab", "n250a"}) {
            search(text).andExpect(jsonPath("$.content[*].id", contains(ids(job))));
        }
        search("WN 250 AB").andExpect(jsonPath("$.content[*].id", containsInAnyOrder(ids(job, otherCarsAbs))));
        search("ЊН250").andExpect(status().isOk()).andExpect(jsonPath("$.content", empty()));
    }

    /** Dashes don't count in a plate, so a dash alone would otherwise be in every one. */
    @Test
    void aDashAlone_isNotFoundInAPlate_onlyInATextThatHasOne() throws Exception {
        job("WN-260", "Не пали", "Сменет акумулатор");
        WorkOrder withADash = job("WN 261", "Не пали", "Проверено - во ред");

        search("WN26 -").andExpect(jsonPath("$.content[*].id", contains(ids(withADash))));
    }

    @Test
    void anEmptyText_isNoFilter() throws Exception {
        User own = createMechanic("wn.empty", "Празно Историски", PASSWORD);
        WorkOrder job = completed(car("WN 270"), own, daysAgo(3));

        for (String text : new String[]{"", "   ", "\u00A0"}) {
            history("mechanicId", own.getId(), "search", text)
                    .andExpect(jsonPath("$.content[*].id", contains(ids(job))));
        }
    }

    /** Each of the other jobs fails only one filter, so without that filter it's there too. */
    @Test
    void theFilters_workTogether() throws Exception {
        Make make = make("Opel");
        User other = createMechanic("wn.other", "Друг Историски", PASSWORD);
        Instant noon = Instant.parse("2013-06-10T10:00:00Z");
        String pads = "Сменети плочки";
        WorkOrder match = job(car("WN 280"), this.mechanic, noon, REASON, pads);
        WorkOrder earlier = job(car("WN 281"), this.mechanic, Instant.parse("2013-06-09T10:00:00Z"), REASON, pads);
        WorkOrder later = job(car("WN 282"), this.mechanic, Instant.parse("2013-06-11T10:00:00Z"), REASON, pads);
        WorkOrder othersWork = job(car("WN 283"), other, noon, REASON, pads);
        Vehicle fiat = vehicle("WN 284", "Fiat", "Panda", 2010, owner());
        WorkOrder otherMake = job(fiat, this.mechanic, noon, REASON, pads);
        WorkOrder otherText = job(car("WN 285"), this.mechanic, noon, "Не пали", "Сменет акумулатор");
        Object[] all = {"from", "2013-06-10", "to", "2013-06-10", "mechanicId", this.mechanic.getId(),
                "makeId", make.getId(), "search", "WN28 плочки"};

        history(all).andExpect(jsonPath("$.content[*].id", contains(ids(match))));
        history(changed(all, "from", "2013-01-01"))
                .andExpect(jsonPath("$.content[*].id", contains(ids(match, earlier))));
        history(changed(all, "to", "2013-12-31"))
                .andExpect(jsonPath("$.content[*].id", contains(ids(later, match))));
        history(changed(all, "mechanicId", ""))
                .andExpect(jsonPath("$.content[*].id", contains(ids(othersWork, match))));
        history(changed(all, "makeId", ""))
                .andExpect(jsonPath("$.content[*].id", contains(ids(otherMake, match))));
        history(changed(all, "search", "WN28"))
                .andExpect(jsonPath("$.content[*].id", contains(ids(otherText, match))));
    }

    /**
     * Every field gives another order. The plates would be in another one if their spaces and dashes counted, two
     * customers have the same last name, and the make "Historic" is added after the fixed ones, which are saved in the
     * order of their names.
     */
    @Test
    void theHistory_canBeSortedByEachOfItsFields_bothWays() throws Exception {
        WorkOrder first = job(vehicle("WNS-1", "Opel", "Astra", 2010, customer("Ана", "Весков", "071 810 001")),
                createMechanic("wn.sort.b", "Бобан Редослед", PASSWORD), daysAgo(4), REASON, "Завршено");
        WorkOrder second = job(vehicle("WNS 2", "Audi", "A4", 2012, customer("Борис", "Аврамов", "071 810 002")),
                createMechanic("wn.sort.v", "Вера Редослед", PASSWORD), daysAgo(2), REASON, "Завршено");
        WorkOrder third = job(vehicle("WNS-3", "Toyota", "Yaris", 2014, customer("Петар", "Весков", "071 810 003")),
                createMechanic("wn.sort.a", "Аце Редослед", PASSWORD), daysAgo(3), REASON, "Завршено");
        WorkOrder fourth = job(vehicle("WNS 4", "Historic", "One", 2016, customer("Виктор", "Ристов", "071 810 004")),
                createMechanic("wn.sort.g", "Горан Редослед", PASSWORD), daysAgo(5), REASON, "Завршено");

        assertSorted("completedAt", fourth, first, third, second);
        assertSorted("plate", first, second, third, fourth);
        assertSorted("make", second, fourth, first, third);
        assertSorted("mechanic", third, first, second, fourth);
        assertSorted("customer", second, first, third, fourth);
        search("WNS").andExpect(jsonPath("$.content[*].id", contains(ids(second, third, first, fourth))));
    }

    @Test
    void jobsThatAreTheSameInTheChosenField_comeWithTheLastCompletedFirst_whicheverWayItIsSorted() throws Exception {
        Vehicle car = car("WN 290");
        WorkOrder middle = completed(car, this.mechanic, daysAgo(5));
        WorkOrder newest = completed(car, this.mechanic, daysAgo(1));
        WorkOrder oldest = completed(car, this.mechanic, daysAgo(9));
        WorkOrder oldestToo = completed(car, this.mechanic, oldest.getCompletedAt());

        for (String field : List.of("plate", "make", "mechanic", "customer")) {
            for (String direction : List.of("asc", "desc")) {
                history("search", "WN290", "sort", field + "," + direction)
                        .andExpect(jsonPath("$.content[*].id", contains(ids(newest, middle, oldestToo, oldest))));
            }
        }
        search("WN290").andExpect(jsonPath("$.content[*].id", contains(ids(newest, middle, oldestToo, oldest))));
        history("search", "WN290", "sort", "completedAt,asc")
                .andExpect(jsonPath("$.content[*].id", contains(ids(oldestToo, oldest, middle, newest))));
    }

    @Test
    void anyOtherSort_isRefused() throws Exception {
        for (String sort : new String[]{"id", "reason", "model", "mileageAtIntake,desc", "vehicle.plateKey",
                "customer.phone"}) {
            history("sort", sort).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("SORT_NOT_SUPPORTED"));
        }
    }

    @Test
    void theJobs_come20PerPage_inTheChosenOrderAcrossThePages() throws Exception {
        List<WorkOrder> jobs = IntStream.rangeClosed(1, 21)
                .mapToObj(day -> completed(car("WNP %02d".formatted(22 - day)), this.mechanic, daysAgo(day))).toList();
        WorkOrder oldest = jobs.getLast();

        search("WNP").andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(21))
                .andExpect(jsonPath("$.page.totalPages").value(2))
                .andExpect(jsonPath("$.content[*].id", contains(ids(jobs.subList(0, 20).toArray(WorkOrder[]::new)))));
        history("search", "WNP", "page", 1).andExpect(jsonPath("$.content[*].id", contains(ids(oldest))));
        history("search", "WNP", "sort", "plate,asc").andExpect(jsonPath("$.content[0].id").value(oldest.getId()));
        history("search", "WNP", "sort", "plate,asc", "page", 1)
                .andExpect(jsonPath("$.content[*].id", contains(ids(jobs.getFirst()))));
    }

    @Test
    void aFilterThatCanNotBeRead_isAnInvalidRequest() throws Exception {
        for (String[] wrong : new String[][]{{"from", "24.12.2026"}, {"from", "2026-02-30"}, {"to", "2026-12"},
                {"to", "утре"}, {"mechanicId", "Марко"}, {"makeId", "Opel"}}) {
            history(wrong[0], wrong[1]).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Test
    void theStaffForTheFilter_areTheAdmin_thenTheActiveMechanicsByName_thenTheDeactivatedOnes() throws Exception {
        User second = createMechanic("wn.staff.v", "Виктор Вработен", PASSWORD);
        User first = createMechanic("wn.staff.b", "Бобан Вработен", PASSWORD);
        User secondWhoLeft = createMechanic("wn.staff.g", "Гоце Вработен", PASSWORD);
        User firstWhoLeft = createMechanic("wn.staff.a", "Аце Вработен", PASSWORD);
        act("users", secondWhoLeft, "deactivate").andExpect(status().isOk());
        act("users", firstWhoLeft, "deactivate").andExpect(status().isOk());

        ResultActions staff = staff()
                .andExpect(jsonPath("$[0].id").value(adminUser().getId()))
                .andExpect(jsonPath("$[0].name").value(adminUser().getName()))
                .andExpect(jsonPath(withId("$[%s].name", firstWhoLeft)).value("Аце Вработен"));

        List<Integer> order = read(staff, "$[*].id");
        assertThat(order).containsSubsequence(ids(first, second, firstWhoLeft, secondWhoLeft))
                .doesNotHaveDuplicates().hasSize((int) this.userRepository.count());
        List<Boolean> active = read(staff, "$[*].active");
        assertThat(active.lastIndexOf(true)).as("nobody active comes after someone who left")
                .isLessThan(active.indexOf(false));
        assertThat(fields(staff, "$[0]")).containsExactlyInAnyOrder("id", "name", "active");

        act("users", firstWhoLeft, "reactivate").andExpect(status().isOk());
        order = read(staff(), "$[*].id");
        assertThat(order).containsSubsequence(ids(firstWhoLeft, first, second, secondWhoLeft));
    }

    private ResultActions staff() throws Exception {
        return this.mockMvc.perform(get("/api/users/staff").session(this.admin)).andExpect(status().isOk());
    }

    /** @param parameters names and values: {@code "from", "2026-01-01", "mechanicId", 2} */
    private ResultActions history(Object... parameters) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/history").session(this.admin);
        for (int i = 0; i < parameters.length; i += 2) {
            request.param((String) parameters[i], String.valueOf(parameters[i + 1]));
        }
        return this.mockMvc.perform(request);
    }

    private ResultActions search(String text) throws Exception {
        return history("search", text);
    }

    /** The same parameters with another value for this one; an empty value is a filter that isn't used. */
    private static Object[] changed(Object[] parameters, String name, Object value) {
        Object[] changed = parameters.clone();
        changed[List.of(parameters).indexOf(name) + 1] = value;
        return changed;
    }

    /** The jobs with a WNS plate come in this order by the field, and in the opposite one descending. */
    private void assertSorted(String field, WorkOrder... ascending) throws Exception {
        history("search", "WNS", "sort", field + ",asc")
                .andExpect(jsonPath("$.content[*].id", contains(ids(ascending))));
        history("search", "WNS", "sort", field + ",desc")
                .andExpect(jsonPath("$.content[*].id",
                        contains(ids(List.of(ascending).reversed().toArray(WorkOrder[]::new)))));
    }

    /** A completed job with these texts and parts. */
    private WorkOrder job(String plate, String reason, String workDone, String... parts) {
        return job(car(plate), this.mechanic, daysAgo(3), reason, workDone, parts);
    }

    private WorkOrder job(Vehicle vehicle, User mechanic, Instant completedAt, String reason, String workDone,
                          String... parts) {
        WorkOrder job = completed(vehicle, mechanic, completedAt);
        job.setReason(reason);
        job.setWorkDone(workDone);
        job = this.workOrderRepository.save(job);
        for (String part : parts) {
            usedPart(job, part, "1");
        }
        return job;
    }

    private Customer owner() {
        return customer("Нада", "Архивска", "071 800 001");
    }

    private Vehicle car(String plate) {
        return vehicle(plate, "Opel", "Astra", 2010, owner());
    }
}
