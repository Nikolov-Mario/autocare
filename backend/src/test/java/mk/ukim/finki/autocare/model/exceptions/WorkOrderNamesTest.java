package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * How a refusal names a work order: the day the car came in, the status and the start of the reason. How it lists
 * several, and how it counts them, with the Macedonian singular and plural.
 */
class WorkOrderNamesTest {

    private static final ZoneId SKOPJE = ZoneId.of("Europe/Skopje");
    private static final Instant NOON = Instant.parse("2026-12-19T11:00:00Z");

    @Test
    void aWorkOrder_isNamedByItsDay_itsStatus_andItsReason() {
        assertThat(WorkOrderNames.of(arrival("Чука напред лево при кочење", NOON), SKOPJE))
                .isEqualTo("налог од 19.12.2026, „Отворен“ (Чука напред лево при кочење)");
    }

    /** A booking is made weeks before the car comes. */
    @Test
    void theDay_isWhenTheCarCameIn_notWhenTheRecordWasCreated() {
        WorkOrderStatusChange arrival = arrival("Редовен сервис", NOON);
        arrival.getWorkOrder().setCreatedAt(Instant.parse("2026-12-01T09:00:00Z"));

        assertThat(WorkOrderNames.of(arrival, SKOPJE)).startsWith("налог од 19.12.2026,");
    }

    @Test
    void theDay_isTheShops_alsoJustAfterMidnight() {
        assertThat(WorkOrderNames.of(arrival("Не пали", Instant.parse("2026-12-18T22:59:00Z")), SKOPJE))
                .startsWith("налог од 18.12.2026,");
        assertThat(WorkOrderNames.of(arrival("Не пали", Instant.parse("2026-12-18T23:00:00Z")), SKOPJE))
                .startsWith("налог од 19.12.2026,");
    }

    /** The status is the one the work order has now, not the one it came in with. */
    @ParameterizedTest
    @CsvSource({"BOOKED, Закажан", "OPEN, Отворен", "IN_PROGRESS, Во тек", "WAITING_FOR_PARTS, Чека делови",
            "COMPLETED, Завршен", "CANCELLED, Откажан", "NO_SHOW, Не се појави"})
    void theStatus_isInMacedonian(WorkOrderStatus status, String name) {
        WorkOrderStatusChange arrival = arrival("Не пали", NOON);
        arrival.getWorkOrder().setStatus(status);

        assertThat(WorkOrderNames.of(arrival, SKOPJE)).contains("„" + name + "“");
    }

    @Test
    void aReasonOver60Characters_isCut() {
        assertThat(reasonShownFor("а".repeat(60))).isEqualTo("а".repeat(60));
        assertThat(reasonShownFor("а".repeat(61))).isEqualTo("а".repeat(60) + "…");
        assertThat(reasonShownFor("а".repeat(59) + " без празно место пред точките"))
                .isEqualTo("а".repeat(59) + "…");
    }

    @Test
    void lineBreaksInTheReason_becomeSpaces() {
        assertThat(reasonShownFor("Чука напред\n\n  и свети\tламбичка")).isEqualTo("Чука напред и свети ламбичка");
    }

    @Test
    void anEmoji_isNeverCutInHalf() {
        assertThat(reasonShownFor("🚗".repeat(61))).isEqualTo("🚗".repeat(60) + "…");
    }

    @Test
    void oneWorkOrderInTheWay_isNamed() {
        assertThat(inTheWay(arrival("Не пали", NOON))).isEqualTo("е во сервисот: "
                + "налог од 19.12.2026, „Отворен“ (Не пали). Прво завршете го или откажете го налогот.");
    }

    @Test
    void several_areAllListed() {
        WorkOrderStatusChange newest = arrival("Не пали", NOON);
        WorkOrderStatusChange older = arrival("Друга причина", NOON.minusSeconds(86_400));

        assertThat(inTheWay(newest, older)).isEqualTo("е во сервисот: налог од 19.12.2026, „Отворен“ (Не пали); "
                + "налог од 18.12.2026, „Отворен“ (Друга причина). Прво завршете ги или откажете ги налозите.");
    }

    @ParameterizedTest
    @CsvSource({"1, еден сервисен налог", "2, 2 сервисни налози", "11, 11 сервисни налози", "21, 21 сервисен налог",
            "22, 22 сервисни налози", "101, 101 сервисен налог", "111, 111 сервисни налози"})
    void theCount_usesTheSingularForNumbersEndingIn1_butNotIn11(long number, String text) {
        assertThat(WorkOrderNames.count(number)).isEqualTo(text);
    }

    private static String inTheWay(WorkOrderStatusChange... newestFirst) {
        return new UnfinishedWork(List.of(newestFirst), List.of(), SKOPJE).describe("е во сервисот", false);
    }

    private static String reasonShownFor(String reason) {
        String name = WorkOrderNames.of(arrival(reason, NOON), SKOPJE);
        return name.substring(name.indexOf('(') + 1, name.length() - 1);
    }

    private static WorkOrderStatusChange arrival(String reason, Instant at) {
        WorkOrder workOrder = new WorkOrder(new Vehicle(), new Customer(), WorkOrderStatus.OPEN, reason);
        workOrder.setCreatedAt(at);
        return new WorkOrderStatusChange(workOrder, null, WorkOrderStatus.OPEN, new User(), at);
    }
}
