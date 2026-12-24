package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.dto.MechanicChangeDto;
import mk.ukim.finki.autocare.model.dto.NewWalkInDto;
import mk.ukim.finki.autocare.model.dto.PartLineDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderCreatedResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDetailResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDto;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.model.exceptions.CustomerInactiveException;
import mk.ukim.finki.autocare.model.exceptions.MechanicInactiveException;
import mk.ukim.finki.autocare.model.exceptions.PartLineNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.UserNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.VehicleAlreadyInShopException;
import mk.ukim.finki.autocare.model.exceptions.VehicleInactiveException;
import mk.ukim.finki.autocare.model.exceptions.VehicleNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderEditedException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderNotAssignedToYouException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.WorkOrderReadOnlyException;
import mk.ukim.finki.autocare.repository.CustomerRepository;
import mk.ukim.finki.autocare.repository.PartLineRepository;
import mk.ukim.finki.autocare.repository.UserRepository;
import mk.ukim.finki.autocare.repository.VehicleRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.repository.WorkOrderStatusChangeRepository;
import mk.ukim.finki.autocare.service.WorkOrderStatusService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The work order rules in the service: which car may come in and who may be given the work, one save for the whole
 * form that counts only for an up-to-date page, read-only once finished, and what the boards ask the database for.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WorkOrderServiceTest {

    private static final ZoneId SKOPJE = ZoneId.of("Europe/Skopje");
    private static final Long ID = 1L;

    @Mock
    private WorkOrderRepository workOrderRepository;

    @Mock
    private PartLineRepository partLineRepository;

    @Mock
    private WorkOrderStatusChangeRepository statusChangeRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WorkOrderStatusService workOrderStatusService;

    private WorkOrderServiceImpl service;

    private User admin;
    private User marko;
    private User stefan;
    private User goran;
    private Customer zoran;
    private Vehicle golf;

    @BeforeEach
    void setUp() {
        this.service = serviceAt(Instant.parse("2026-12-21T10:00:00Z"));
        this.admin = user(10L, "Никола Трајковски", Role.ROLE_ADMIN);
        this.marko = user(11L, "Марко Петровски", Role.ROLE_MECHANIC);
        this.stefan = user(12L, "Стефан Илиевски", Role.ROLE_MECHANIC);
        this.goran = user(13L, "Горан Ристовски", Role.ROLE_MECHANIC);
        this.goran.setActive(false);

        this.zoran = new Customer("Зоран", "Димовски", "+38970123456");
        this.zoran.setId(30L);
        this.golf = new Vehicle("SK 1234 AB", "SK1234AB", new Make("Volkswagen"), "Golf", 2015, this.zoran);
        this.golf.setId(20L);
        when(this.vehicleRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(this.golf));
        when(this.customerRepository.findByIdForUpdate(30L)).thenReturn(Optional.of(this.zoran));
        when(this.workOrderRepository.save(any(WorkOrder.class))).thenAnswer(call -> {
            WorkOrder saved = call.getArgument(0);
            saved.setId(ID);
            return saved;
        });
    }

    @Test
    void walkIn_startsAsOpen_forTheCurrentOwner_withTheFirstLogLine() {
        WorkOrderCreatedResponse response = this.service.addWalkIn(10L,
                new NewWalkInDto(20L, "  Чука напред\nлево при кочење \n", null));

        assertThat(response).isEqualTo(new WorkOrderCreatedResponse(ID, WorkOrderStatus.OPEN));
        WorkOrder saved = savedWorkOrder();
        assertThat(saved.getVehicle()).isSameAs(this.golf);
        assertThat(saved.getCustomer()).isSameAs(this.zoran);
        assertThat(saved.getStatus()).isEqualTo(WorkOrderStatus.OPEN);
        assertThat(saved.getReason()).as("line breaks inside stay").isEqualTo("Чука напред\nлево при кочење");
        assertThat(saved.getMechanic()).isNull();
        assertThat(saved.getScheduledAt()).isNull();
        verify(this.workOrderStatusService).startLog(saved, this.admin);
    }

    @Test
    void walkIn_mayBeGivenToAnActiveMechanic_orToTheAdmin_andStillStartsAsOpen() {
        for (User mechanic : List.of(this.marko, this.admin)) {
            assertThat(this.service.addWalkIn(10L, walkIn(mechanic.getId())).status()).isEqualTo(WorkOrderStatus.OPEN);
        }

        ArgumentCaptor<WorkOrder> saved = ArgumentCaptor.forClass(WorkOrder.class);
        verify(this.workOrderRepository, times(2)).save(saved.capture());
        assertThat(saved.getAllValues()).extracting(WorkOrder::getMechanic).containsExactly(this.marko, this.admin);
    }

    @Test
    void walkIn_forADeactivatedMechanic_isRefused_namingThem() {
        assertRefusedWalkIn(walkIn(this.goran.getId()));

        assertThatThrownBy(() -> this.service.addWalkIn(10L, walkIn(this.goran.getId())))
                .isInstanceOfSatisfying(MechanicInactiveException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("MECHANIC_INACTIVE");
                    assertThat(ex.getField()).isEqualTo("mechanicId");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("userId", 13L, "name", "Горан Ристовски"));
                });
    }

    @Test
    void walkIn_forAnUnknownVehicleOrMechanic_isNotFound() {
        assertThatThrownBy(() -> this.service.addWalkIn(10L, new NewWalkInDto(404L, "Не пали", null)))
                .isInstanceOf(VehicleNotFoundException.class);
        assertThatThrownBy(() -> this.service.addWalkIn(10L, walkIn(404L))).isInstanceOf(UserNotFoundException.class);
        verify(this.workOrderRepository, never()).save(any());
    }

    @Test
    void walkIn_ofAnInactiveVehicle_isRefused_beforeItsInactiveOwner() {
        this.golf.setActive(false);
        this.zoran.setActive(false);

        assertThatThrownBy(() -> this.service.addWalkIn(10L, walkIn(null)))
                .isInstanceOfSatisfying(VehicleInactiveException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo("VEHICLE_INACTIVE");
                    assertThat(ex.getField()).isEqualTo("vehicleId");
                });
        assertRefusedWalkIn(walkIn(null));
    }

    @Test
    void walkIn_ofAnInactiveCustomersCar_isRefused_underTheVehicle() {
        this.zoran.setActive(false);

        assertThatThrownBy(() -> this.service.addWalkIn(10L, walkIn(null)))
                .isInstanceOfSatisfying(CustomerInactiveException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo("CUSTOMER_INACTIVE");
                    assertThat(ex.getField()).isEqualTo("vehicleId");
                });
        assertRefusedWalkIn(walkIn(null));
    }

    @Test
    void walkIn_ofACarThatIsInTheShop_isRefused_namingTheJobThatIsThere() {
        WorkOrder existing = workOrder(WorkOrderStatus.WAITING_FOR_PARTS, this.marko);
        when(this.workOrderRepository.findArrivalsByVehicle(this.golf, WorkOrderStatus.IN_SHOP)).thenReturn(List.of(
                new WorkOrderStatusChange(existing, null, WorkOrderStatus.OPEN, this.admin,
                        Instant.parse("2026-12-19T08:00:00Z"))));

        assertThatThrownBy(() -> this.service.addWalkIn(10L, walkIn(null)))
                .isInstanceOfSatisfying(VehicleAlreadyInShopException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("VEHICLE_ALREADY_IN_SHOP");
                    assertThat(ex.getField()).isEqualTo("vehicleId");
                    assertThat(ex.getMessage()).isEqualTo("Возилото SK 1234 AB е веќе во сервисот: "
                            + "налог од 19.12.2026, „Чека делови“ (Чука напред лево при кочење).");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("vehicleId", 20L, "plate", "SK 1234 AB",
                            "workOrderId", ID, "status", WorkOrderStatus.WAITING_FOR_PARTS));
                });
        assertRefusedWalkIn(walkIn(null));
    }

    /** The car is checked first and the mechanic last, so the form's first problem is the one that's shown. */
    @Test
    void walkIn_withAnInactiveVehicleAndMechanic_namesTheVehicle() {
        this.golf.setActive(false);

        assertThatThrownBy(() -> this.service.addWalkIn(10L, walkIn(this.goran.getId())))
                .isInstanceOf(VehicleInactiveException.class);
    }

    @Test
    void open_isForTheAdminAndTheAssignedMechanicOnly() {
        workOrder(WorkOrderStatus.COMPLETED, this.marko);

        assertThat(this.service.findById(ID, 10L).id()).isEqualTo(ID);
        assertThat(this.service.findById(ID, 11L).id()).isEqualTo(ID);
        assertThatThrownBy(() -> this.service.findById(ID, 12L))
                .isInstanceOf(WorkOrderNotAssignedToYouException.class);
    }

    @Test
    void aMechanic_canNotOpenOrEditAnUnassignedWorkOrder() {
        workOrder(WorkOrderStatus.OPEN, null);

        assertThatThrownBy(() -> this.service.findById(ID, 11L))
                .isInstanceOf(WorkOrderNotAssignedToYouException.class);
        assertThatThrownBy(() -> this.service.edit(ID, 11L, form(0)))
                .isInstanceOf(WorkOrderNotAssignedToYouException.class);
    }

    @Test
    void anUnknownWorkOrder_isNotFound_onEveryCall() {
        assertThatThrownBy(() -> this.service.findById(404L, 10L)).isInstanceOf(WorkOrderNotFoundException.class);
        assertThatThrownBy(() -> this.service.edit(404L, 10L, form(0))).isInstanceOf(WorkOrderNotFoundException.class);
        assertThatThrownBy(() -> this.service.assign(404L, new MechanicChangeDto(11L)))
                .isInstanceOf(WorkOrderNotFoundException.class);
    }

    @Test
    void edit_savesTheWholeForm_tidied_andCountsOneChange() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, this.marko);
        workOrder.setEditVersion(3);

        WorkOrderDetailResponse saved = this.service.edit(ID, 11L, new WorkOrderDto(3, new BigDecimal("152300"),
                " Сменети плочки\nи дискови \n", "   ",
                List.of(new PartLineDto(null, "  Масло   5W-30 (литри) ", new BigDecimal("4.5")))));

        assertThat(workOrder.getMileageAtIntake()).isEqualTo(152_300);
        assertThat(workOrder.getWorkDone()).isEqualTo("Сменети плочки\nи дискови");
        assertThat(workOrder.getInternalNotes()).as("only spaces is empty").isNull();
        assertThat(saved.editVersion()).isEqualTo(4);
        ArgumentCaptor<PartLine> part = ArgumentCaptor.forClass(PartLine.class);
        verify(this.partLineRepository).save(part.capture());
        assertThat(part.getValue().getName()).isEqualTo("Масло 5W-30 (литри)");
        assertThat(part.getValue().getQuantity()).isEqualByComparingTo("4.5");
        assertThat(part.getValue().getWorkOrder()).isSameAs(workOrder);
    }

    @Test
    void edit_ofOneField_countsAsAChange_whicheverItIs() {
        for (WorkOrderDto form : List.of(
                new WorkOrderDto(0, new BigDecimal("1"), null, null, List.of()),
                new WorkOrderDto(0, null, "Сменети плочки", null, List.of()),
                new WorkOrderDto(0, null, null, "Клиентот чека", List.of()),
                new WorkOrderDto(0, null, null, null, List.of(new PartLineDto(null, "Плочки", BigDecimal.ONE))))) {
            WorkOrder workOrder = workOrder(WorkOrderStatus.OPEN, null);

            this.service.edit(ID, 10L, form);

            assertThat(workOrder.getEditVersion()).as(form.toString()).isEqualTo(1);
        }
    }

    @Test
    void edit_thatChangesNothing_doesNotCount_andTouchesNoPart() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, this.marko);
        workOrder.setMileageAtIntake(152_300);
        workOrder.setWorkDone("Сменети плочки");
        PartLine pads = part(7L, workOrder, "Плочки", "4.00");

        this.service.edit(ID, 11L, new WorkOrderDto(0, new BigDecimal("152300"), "Сменети плочки ", "",
                List.of(new PartLineDto(7L, " Плочки", new BigDecimal("4")))));

        assertThat(workOrder.getEditVersion()).isZero();
        assertThat(pads.getQuantity()).isEqualTo(new BigDecimal("4.00"));
        verify(this.partLineRepository, never()).save(any());
        verify(this.partLineRepository).deleteAll(argThat((Iterable<PartLine> removed) -> !removed.iterator().hasNext()));
    }

    @Test
    void edit_fromAnOutdatedPage_isRefused_andSavesNothing() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, this.marko);
        workOrder.setWorkDone("Сменети плочки");
        workOrder.setEditVersion(4);

        for (int outdated : new int[]{3, 0, 5}) {
            assertThatThrownBy(() -> this.service.edit(ID, 11L, form(outdated)))
                    .isInstanceOfSatisfying(WorkOrderEditedException.class, ex -> {
                        assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                        assertThat(ex.getCode()).isEqualTo("WORK_ORDER_EDITED");
                        assertThat(ex.getDetails()).isEqualTo(Map.of("workOrderId", ID));
                    });
        }
        assertThat(workOrder.getWorkDone()).isEqualTo("Сменети плочки");
        verify(this.partLineRepository, never()).save(any());
    }

    @Test
    void edit_withAPartOfAnotherWorkOrder_orTheSamePartTwice_isRefused() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, this.marko);
        part(7L, workOrder, "Плочки", "4.00");
        PartLineDto pads = new PartLineDto(7L, "Плочки", new BigDecimal("4"));

        assertThatThrownBy(() -> this.service.edit(ID, 11L, new WorkOrderDto(0, null, null, null,
                List.of(pads, new PartLineDto(8L, "Туѓ дел", BigDecimal.ONE)))))
                .isInstanceOfSatisfying(PartLineNotFoundException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("PART_LINE_NOT_FOUND");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("partLineId", 8L));
                });
        assertThatThrownBy(() -> this.service.edit(ID, 11L, new WorkOrderDto(0, null, null, null, List.of(pads, pads))))
                .isInstanceOf(PartLineNotFoundException.class);
    }

    @ParameterizedTest
    @EnumSource(WorkOrderStatus.class)
    void edit_worksOnlyWhileTheJobIsUnfinishedInTheShop_andAssign_alsoOnABooking(WorkOrderStatus status) {
        WorkOrder workOrder = workOrder(status, this.marko);

        if (WorkOrderStatus.IN_SHOP.contains(status) || status == WorkOrderStatus.BOOKED) {
            if (status == WorkOrderStatus.BOOKED) {
                assertReadOnly(status, () -> this.service.edit(ID, 10L, form(0)));
            } else {
                this.service.edit(ID, 11L, form(0));
            }
            this.service.assign(ID, new MechanicChangeDto(12L));
            assertThat(workOrder.getMechanic()).isSameAs(this.stefan);
            assertThat(workOrder.getStatus()).as("the status stays").isEqualTo(status);
            return;
        }
        assertReadOnly(status, () -> this.service.edit(ID, 10L, form(0)));
        assertReadOnly(status, () -> this.service.assign(ID, new MechanicChangeDto(12L)));
        assertReadOnly(status, () -> this.service.assign(ID, new MechanicChangeDto(null)));
        assertThat(workOrder.getMechanic()).isSameAs(this.marko);
        assertThat(workOrder.getEditVersion()).isZero();
    }

    /** On a completed work order, being read-only is said before the page being outdated. */
    @Test
    void edit_ofACompletedWorkOrder_fromAnOutdatedPage_saysThatItIsReadOnly() {
        workOrder(WorkOrderStatus.COMPLETED, this.marko).setEditVersion(4);

        assertReadOnly(WorkOrderStatus.COMPLETED, () -> this.service.edit(ID, 11L, form(3)));
    }

    @Test
    void assign_toNobody_orToTheAdmin_isAllowed() {
        WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, this.marko);

        assertThat(this.service.assign(ID, new MechanicChangeDto(null)).mechanic()).isNull();
        assertThat(workOrder.getMechanic()).isNull();

        assertThat(this.service.assign(ID, new MechanicChangeDto(10L)).mechanic().name()).isEqualTo("Никола Трајковски");
    }

    /** Also when the job is already theirs, because it was reopened after they were deactivated. */
    @Test
    void assign_toADeactivatedMechanic_isRefused_andKeepsTheOldOne() {
        for (User current : List.of(this.marko, this.goran)) {
            WorkOrder workOrder = workOrder(WorkOrderStatus.IN_PROGRESS, current);

            assertThatThrownBy(() -> this.service.assign(ID, new MechanicChangeDto(13L)))
                    .isInstanceOf(MechanicInactiveException.class);
            assertThat(workOrder.getMechanic()).isSameAs(current);
        }
        assertThatThrownBy(() -> this.service.assign(ID, new MechanicChangeDto(404L)))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void theBoard_countsTodayFromMidnightInTheShop() {
        serviceAt(Instant.parse("2026-12-21T22:59:59Z")).findBoard(null, false, null);
        verify(this.workOrderRepository).findOnBoard(WorkOrderStatus.IN_SHOP, Instant.parse("2026-12-20T23:00:00Z"),
                null, false, "%%");

        serviceAt(Instant.parse("2026-12-21T23:00:00Z")).findBoard(null, false, null);
        verify(this.workOrderRepository).findOnBoard(WorkOrderStatus.IN_SHOP, Instant.parse("2026-12-21T23:00:00Z"),
                null, false, "%%");

        // In summer the shop is two hours ahead of UTC.
        serviceAt(Instant.parse("2026-07-01T22:30:00Z")).findBoard(null, false, null);
        verify(this.workOrderRepository).findOnBoard(WorkOrderStatus.IN_SHOP, Instant.parse("2026-07-01T22:00:00Z"),
                null, false, "%%");
    }

    @Test
    void theBoardsSearch_looksForThePlateWithoutSpacesAndDashes_andTakesSpecialCharactersAsTyped() {
        Instant today = Instant.parse("2026-12-20T23:00:00Z");

        this.service.findBoard(2L, false, " sk-12 34");
        verify(this.workOrderRepository).findOnBoard(WorkOrderStatus.IN_SHOP, today, 2L, false, "%SK1234%");

        this.service.findBoard(null, true, "5%_!");
        verify(this.workOrderRepository).findOnBoard(WorkOrderStatus.IN_SHOP, today, null, true, "%5!%!_!!%");
    }

    @Test
    void aMechanicsBoard_asksForTheirOwnWorkOrdersOnly() {
        this.service.findMine(11L);

        verify(this.workOrderRepository).findOnBoard(WorkOrderStatus.IN_SHOP, Instant.parse("2026-12-20T23:00:00Z"),
                11L, false, "%%");
    }

    private WorkOrderServiceImpl serviceAt(Instant now) {
        return new WorkOrderServiceImpl(this.workOrderRepository, this.partLineRepository,
                this.statusChangeRepository, this.vehicleRepository, this.customerRepository, this.userRepository,
                this.workOrderStatusService, Clock.fixed(now, SKOPJE));
    }

    private static NewWalkInDto walkIn(Long mechanicId) {
        return new NewWalkInDto(20L, "Чука напред лево при кочење", mechanicId);
    }

    /** A form that fills in the work done. */
    private static WorkOrderDto form(int editVersion) {
        return new WorkOrderDto(editVersion, null, "Сменето масло", null, List.of());
    }

    private WorkOrder workOrder(WorkOrderStatus status, User mechanic) {
        WorkOrder workOrder = new WorkOrder(this.golf, this.zoran, status, "Чука напред лево при кочење");
        workOrder.setId(ID);
        workOrder.setMechanic(mechanic);
        when(this.workOrderRepository.findById(ID)).thenReturn(Optional.of(workOrder));
        when(this.workOrderRepository.findByIdForUpdate(ID)).thenReturn(Optional.of(workOrder));
        return workOrder;
    }

    private PartLine part(Long id, WorkOrder workOrder, String name, String quantity) {
        PartLine part = new PartLine(workOrder, name, new BigDecimal(quantity));
        part.setId(id);
        when(this.partLineRepository.findByWorkOrderOrderById(workOrder)).thenReturn(List.of(part));
        return part;
    }

    private User user(Long id, String name, Role role) {
        User user = new User("user" + id, "hash", name, role);
        user.setId(id);
        when(this.userRepository.findById(id)).thenReturn(Optional.of(user));
        return user;
    }

    private WorkOrder savedWorkOrder() {
        ArgumentCaptor<WorkOrder> saved = ArgumentCaptor.forClass(WorkOrder.class);
        verify(this.workOrderRepository).save(saved.capture());
        return saved.getValue();
    }

    private void assertRefusedWalkIn(NewWalkInDto dto) {
        assertThatThrownBy(() -> this.service.addWalkIn(10L, dto)).isNotNull();
        verify(this.workOrderRepository, never()).save(any());
        verify(this.workOrderStatusService, never()).startLog(any(), any());
    }

    private static void assertReadOnly(WorkOrderStatus status, Runnable change) {
        assertThatThrownBy(change::run)
                .isInstanceOfSatisfying(WorkOrderReadOnlyException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("WORK_ORDER_READ_ONLY");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("workOrderId", ID, "status", status));
                });
    }
}
