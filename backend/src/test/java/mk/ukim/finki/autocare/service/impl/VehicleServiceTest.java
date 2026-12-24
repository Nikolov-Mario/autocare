package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.dto.NewVehicleDto;
import mk.ukim.finki.autocare.model.dto.OwnerChangeDto;
import mk.ukim.finki.autocare.model.dto.VehicleDto;
import mk.ukim.finki.autocare.model.dto.VehicleLookupResponse;
import mk.ukim.finki.autocare.model.dto.VehicleResponse;
import mk.ukim.finki.autocare.model.enumerations.FuelType;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.model.exceptions.CustomerInactiveException;
import mk.ukim.finki.autocare.model.exceptions.CustomerNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.MakeNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.PlateAlreadyExistsException;
import mk.ukim.finki.autocare.model.exceptions.SortNotSupportedException;
import mk.ukim.finki.autocare.model.exceptions.VehicleHasUnfinishedWorkException;
import mk.ukim.finki.autocare.model.exceptions.VehicleInUseException;
import mk.ukim.finki.autocare.model.exceptions.VehicleNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.VinAlreadyExistsException;
import mk.ukim.finki.autocare.model.exceptions.YearOutOfRangeException;
import mk.ukim.finki.autocare.repository.CustomerRepository;
import mk.ukim.finki.autocare.repository.MakeRepository;
import mk.ukim.finki.autocare.repository.VehicleRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import java.lang.reflect.RecordComponent;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The vehicle rules in the service: plate and VIN stored normalised and unique, deactivated vehicles included,
 * with the existing vehicle and its owner named; the year from 1950 to next year; vehicles added for and moved to
 * active customers only; what work orders stand in the way of; the lists' search and sort fields; and the plate lookup.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VehicleServiceTest {

    private static final ZoneId SKOPJE = ZoneId.of("Europe/Skopje");
    private static final String VIN = "WVWZZZ1KZFW123456";

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private MakeRepository makeRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private WorkOrderRepository workOrderRepository;

    private VehicleServiceImpl service;
    private Make volkswagen;
    private Customer ana;

    @BeforeEach
    void setUp() {
        this.service = serviceAt(Instant.parse("2026-12-17T12:00:00Z"));
        this.volkswagen = make(1L, "Volkswagen");
        this.ana = customer(10L, "Ана", "Петровска", true);
    }

    @Test
    void add_storesThePlateInUpperCase_withRunsOfSpacesMadeOne_andItsKeyWithoutSpacesAndDashes() {
        givenAddingFor(this.ana);
        when(this.vehicleRepository.findByPlateKey("SK1234AB")).thenReturn(Optional.empty());
        when(this.vehicleRepository.findByVin(VIN)).thenReturn(Optional.empty());

        VehicleResponse saved = this.service.add(new NewVehicleDto(10L, "sk  1234-ab", 1L, "  Golf   Variant ", 2015,
                " wvw zzz 1kz fw123456 ", FuelType.DIESEL, "  "));

        ArgumentCaptor<Vehicle> vehicle = ArgumentCaptor.forClass(Vehicle.class);
        verify(this.vehicleRepository).save(vehicle.capture());
        assertThat(vehicle.getValue().getPlate()).isEqualTo("SK 1234-AB");
        assertThat(vehicle.getValue().getPlateKey()).isEqualTo("SK1234AB");
        assertThat(saved.plate()).isEqualTo("SK 1234-AB");
        assertThat(saved.vin()).isEqualTo(VIN);
        assertThat(saved.model()).isEqualTo("Golf Variant");
        assertThat(saved.make()).isEqualTo("Volkswagen");
        assertThat(saved.year()).isEqualTo(2015);
        assertThat(saved.fuelType()).isEqualTo(FuelType.DIESEL);
        assertThat(saved.notes()).isNull();
        assertThat(saved.active()).isTrue();
        assertThat(saved.owner().id()).isEqualTo(10L);
    }

    @Test
    void add_withAPlateAnotherVehicleHas_isRefused_namingThatVehicleAndItsOwner() {
        givenAddingFor(this.ana);
        when(this.vehicleRepository.findByPlateKey("SK1234AB"))
                .thenReturn(Optional.of(vehicle(20L, "SK 1234 AB", this.ana, true)));

        assertThatThrownBy(() -> this.service.add(newVehicle("sk-1234-ab", null, 2015)))
                .isInstanceOfSatisfying(PlateAlreadyExistsException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("PLATE_ALREADY_EXISTS");
                    assertThat(ex.getField()).isEqualTo("plate");
                    assertThat(ex.getMessage()).isEqualTo(
                            "Возилото SK 1234 AB (Volkswagen Golf, Ана Петровска) веќе ја има оваа табличка.");
                    assertThat(ex.getDetails())
                            .isEqualTo(Map.of("vehicleId", 20L, "plate", "SK 1234 AB", "inactive", false));
                });
        verify(this.vehicleRepository, never()).save(any());
    }

    @Test
    void add_withThePlateOfAnInactiveVehicle_isRefused_offeringToReactivateIt() {
        givenAddingFor(this.ana);
        Customer igor = customer(11L, "Игор", "Стојанов", false);
        when(this.vehicleRepository.findByPlateKey("BT5555CD"))
                .thenReturn(Optional.of(vehicle(21L, "BT 5555 CD", igor, false)));

        assertThatThrownBy(() -> this.service.add(newVehicle("bt-5555-cd", null, 2010)))
                .isInstanceOfSatisfying(PlateAlreadyExistsException.class, ex -> {
                    assertThat(ex.getMessage()).isEqualTo("Неактивното возило BT 5555 CD (Volkswagen Golf, Игор "
                            + "Стојанов) веќе ја има оваа табличка. Можете повторно да го активирате.");
                    assertThat(ex.getDetails()).containsEntry("vehicleId", 21L).containsEntry("inactive", true);
                });
    }

    @Test
    void add_withAVinAnotherVehicleHas_isRefused_namingThatVehicleAndItsOwner() {
        givenAddingFor(this.ana);
        when(this.vehicleRepository.findByPlateKey("SK777XY")).thenReturn(Optional.empty());
        when(this.vehicleRepository.findByVin(VIN)).thenReturn(Optional.of(vehicle(20L, "SK 1234 AB", this.ana, true)));

        assertThatThrownBy(() -> this.service.add(newVehicle("SK 777 XY", "wvwzzz1kzfw123456", 2015)))
                .isInstanceOfSatisfying(VinAlreadyExistsException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo("VIN_ALREADY_EXISTS");
                    assertThat(ex.getField()).isEqualTo("vin");
                    assertThat(ex.getMessage()).isEqualTo(
                            "Возилото SK 1234 AB (Volkswagen Golf, Ана Петровска) веќе го има овој број на шасија.");
                    assertThat(ex.getDetails()).containsEntry("vehicleId", 20L).containsEntry("plate", "SK 1234 AB");
                });
        verify(this.vehicleRepository, never()).save(any());
    }

    @Test
    void add_withoutAVin_isNeverADuplicate_soManyVehiclesCanHaveNone() {
        givenAddingFor(this.ana);
        when(this.vehicleRepository.findByPlateKey(anyString())).thenReturn(Optional.empty());

        for (String noVin : new String[]{null, "", "   "}) {
            assertThat(this.service.add(newVehicle("SK 900 NV", noVin, 2015)).vin()).isNull();
        }
        verify(this.vehicleRepository, never()).findByVin(any());
    }

    @Test
    void edit_keepingItsOwnPlateAndVin_isAllowed() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        golf.setVin(VIN);
        when(this.vehicleRepository.findById(20L)).thenReturn(Optional.of(golf));
        when(this.makeRepository.findById(1L)).thenReturn(Optional.of(this.volkswagen));
        when(this.vehicleRepository.findByPlateKeyAndIdNot("SK1234AB", 20L)).thenReturn(Optional.empty());
        when(this.vehicleRepository.findByVinAndIdNot(VIN, 20L)).thenReturn(Optional.empty());

        VehicleResponse edited = this.service.edit(20L,
                new VehicleDto("SK-1234-AB", 1L, "Golf", 2016, VIN, FuelType.PETROL, "Нова гума"));

        assertThat(edited.plate()).isEqualTo("SK-1234-AB");
        assertThat(edited.year()).isEqualTo(2016);
        assertThat(edited.notes()).isEqualTo("Нова гума");
        verify(this.vehicleRepository, never()).findByPlateKey(anyString());
    }

    @Test
    void edit_refusedForADuplicatePlate_leavesTheVehicleUnchanged() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        when(this.vehicleRepository.findById(20L)).thenReturn(Optional.of(golf));
        when(this.makeRepository.findById(1L)).thenReturn(Optional.of(this.volkswagen));
        when(this.vehicleRepository.findByPlateKeyAndIdNot("SK777XY", 20L))
                .thenReturn(Optional.of(vehicle(30L, "SK 777 XY", this.ana, true)));

        assertThatThrownBy(() -> this.service.edit(20L,
                new VehicleDto("SK 777 XY", 1L, "Passat", 2020, null, FuelType.LPG, "Друго")))
                .isInstanceOf(PlateAlreadyExistsException.class);

        assertThat(golf.getPlate()).isEqualTo("SK 1234 AB");
        assertThat(golf.getModel()).isEqualTo("Golf");
        assertThat(golf.getYear()).isEqualTo(2015);
        assertThat(golf.getFuelType()).isNull();
        assertThat(golf.getNotes()).isNull();
    }

    @Test
    void edit_refusedForTheYear_leavesTheVehicleUnchanged() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        when(this.vehicleRepository.findById(20L)).thenReturn(Optional.of(golf));

        assertThatThrownBy(() -> this.service.edit(20L,
                new VehicleDto("SK 777 XY", 1L, "Passat", 1949, null, null, null)))
                .isInstanceOf(YearOutOfRangeException.class);

        assertThat(golf.getPlate()).isEqualTo("SK 1234 AB");
        assertThat(golf.getModel()).isEqualTo("Golf");
    }

    @Test
    void year_from1950ToNextYear_isAccepted() {
        givenAddingFor(this.ana);
        when(this.vehicleRepository.findByPlateKey(anyString())).thenReturn(Optional.empty());

        assertThat(this.service.add(newVehicle("SK 1950 AA", null, 1950)).year()).isEqualTo(1950);
        assertThat(this.service.add(newVehicle("SK 2027 AA", null, 2027)).year()).isEqualTo(2027);
    }

    @Test
    void year1949_andTheYearAfterNext_areRefused_withTheLimits() {
        when(this.customerRepository.findById(10L)).thenReturn(Optional.of(this.ana));

        for (int year : new int[]{1949, 2028}) {
            assertThatThrownBy(() -> this.service.add(newVehicle("SK 1949 AA", null, year)))
                    .as(String.valueOf(year))
                    .isInstanceOfSatisfying(YearOutOfRangeException.class, ex -> {
                        assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                        assertThat(ex.getCode()).isEqualTo("YEAR_OUT_OF_RANGE");
                        assertThat(ex.getField()).isEqualTo("year");
                        assertThat(ex.getMessage()).isEqualTo("Годината мора да биде од 1950 до 2027.");
                        assertThat(ex.getDetails()).isEqualTo(Map.of("min", 1950, "max", 2027));
                    });
        }
        verify(this.vehicleRepository, never()).save(any());
    }

    @Test
    void nextYear_isCountedInTheShopsTimeZone() {
        // 31.12.2026 at 23:30 UTC is already 01.01.2027 in Skopje, so next year is 2028.
        this.service = serviceAt(Instant.parse("2026-12-31T23:30:00Z"));
        givenAddingFor(this.ana);
        when(this.vehicleRepository.findByPlateKey(anyString())).thenReturn(Optional.empty());

        assertThat(this.service.add(newVehicle("SK 2028 AA", null, 2028)).year()).isEqualTo(2028);
    }

    @Test
    void add_forAnInactiveCustomer_isRefused() {
        Customer igor = customer(11L, "Игор", "Стојанов", false);
        when(this.customerRepository.findById(11L)).thenReturn(Optional.of(igor));

        NewVehicleDto forIgor = new NewVehicleDto(11L, "SK 777 XY", 1L, "Golf", 2015, null, null, null);
        assertThatThrownBy(() -> this.service.add(forIgor))
                .isInstanceOfSatisfying(CustomerInactiveException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("CUSTOMER_INACTIVE");
                    assertThat(ex.getField()).isEqualTo("ownerId");
                    assertThat(ex.getMessage()).isEqualTo("Клиентот Игор Стојанов е неактивен. Прво активирајте го повторно.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("customerId", 11L, "name", "Игор Стојанов"));
                });
        verify(this.vehicleRepository, never()).save(any());
    }

    @Test
    void add_forAnUnknownCustomer_orWithAnUnknownMake_isNotFound() {
        when(this.customerRepository.findById(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> this.service.add(new NewVehicleDto(404L, "SK 777 XY", 1L, "Golf", 2015, null, null, null)))
                .isInstanceOf(CustomerNotFoundException.class);

        when(this.customerRepository.findById(10L)).thenReturn(Optional.of(this.ana));
        when(this.makeRepository.findById(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> this.service.add(new NewVehicleDto(10L, "SK 777 XY", 404L, "Golf", 2015, null, null, null)))
                .isInstanceOfSatisfying(MakeNotFoundException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("MAKE_NOT_FOUND");
                });
    }

    @Test
    void changeOwner_toAnActiveCustomer_movesTheVehicle() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        Customer zoran = customer(12L, "Зоран", "Димовски", true);
        when(this.vehicleRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(golf));
        when(this.customerRepository.findById(12L)).thenReturn(Optional.of(zoran));

        assertThat(this.service.changeOwner(20L, new OwnerChangeDto(12L)).owner().id()).isEqualTo(12L);
        assertThat(golf.getOwner()).isSameAs(zoran);
    }

    @Test
    void changeOwner_toAnInactiveCustomer_isRefused_andKeepsTheOwner() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        when(this.vehicleRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(golf));
        when(this.customerRepository.findById(11L)).thenReturn(Optional.of(customer(11L, "Игор", "Стојанов", false)));

        assertThatThrownBy(() -> this.service.changeOwner(20L, new OwnerChangeDto(11L)))
                .isInstanceOf(CustomerInactiveException.class);
        assertThat(golf.getOwner()).isSameAs(this.ana);
    }

    @Test
    void changeOwner_ofAnInactiveVehicle_isAllowed() {
        Vehicle old = vehicle(21L, "BT 5555 CD", this.ana, false);
        Customer zoran = customer(12L, "Зоран", "Димовски", true);
        when(this.vehicleRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(old));
        when(this.customerRepository.findById(12L)).thenReturn(Optional.of(zoran));

        VehicleResponse moved = this.service.changeOwner(21L, new OwnerChangeDto(12L));

        assertThat(moved.owner().id()).isEqualTo(12L);
        assertThat(moved.active()).isFalse();
    }

    @Test
    void deactivate_worksForAVehicleThatIsNotInTheShop_andReactivateUndoesIt() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        when(this.vehicleRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(golf));
        when(this.vehicleRepository.findById(20L)).thenReturn(Optional.of(golf));

        assertThat(this.service.deactivate(20L).active()).isFalse();
        assertThat(golf.isActive()).isFalse();
        assertThat(this.service.reactivate(20L).active()).isTrue();
        assertThat(golf.isActive()).isTrue();
    }

    @Test
    void delete_removesAVehicleWithoutWorkOrders() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        when(this.vehicleRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(golf));

        this.service.delete(20L);

        verify(this.vehicleRepository).delete(golf);
    }

    @Test
    void delete_ofAVehicleWithWorkOrders_isRefused_sayingHowMany() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        when(this.vehicleRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(golf));
        when(this.workOrderRepository.countByVehicle(golf)).thenReturn(5L);

        assertThatThrownBy(() -> this.service.delete(20L))
                .isInstanceOfSatisfying(VehicleInUseException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("VEHICLE_IN_USE");
                    assertThat(ex.getMessage()).isEqualTo("Возилото SK 1234 AB не може да се избрише: "
                            + "има 5 сервисни налози. Можете да го деактивирате.");
                    assertThat(ex.getDetails())
                            .isEqualTo(Map.of("vehicleId", 20L, "plate", "SK 1234 AB", "workOrderCount", 5L));
                });
        verify(this.vehicleRepository, never()).delete(any());
    }

    @Test
    void deactivate_ofACarInTheShop_isRefused_namingEveryJob_theNewestFirst() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        givenInTheShop(golf);

        assertThatThrownBy(() -> this.service.deactivate(20L))
                .isInstanceOfSatisfying(VehicleHasUnfinishedWorkException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("VEHICLE_IN_SHOP");
                    assertThat(ex.getField()).isNull();
                    assertThat(ex.getMessage()).isEqualTo("Возилото SK 1234 AB не може да се деактивира додека е во "
                            + "сервисот: налог од 16.12.2026, „Отворен“ (Не работи климата); "
                            + "налог од 02.11.2026, „Во тек“ (Редовен сервис). "
                            + "Прво завршете ги или откажете ги налозите.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("vehicleId", 20L, "plate", "SK 1234 AB",
                            "workOrderId", 2L, "status", WorkOrderStatus.OPEN, "inShopCount", 2, "bookingCount", 0));
                });
        assertThat(golf.isActive()).isTrue();
    }

    @Test
    void changeOwner_ofACarInTheShop_isRefused_unlessItIsTheCurrentOwnerAgain() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        givenInTheShop(golf);
        when(this.customerRepository.findById(10L)).thenReturn(Optional.of(this.ana));

        assertThatThrownBy(() -> this.service.changeOwner(20L, new OwnerChangeDto(12L)))
                .isInstanceOf(VehicleHasUnfinishedWorkException.class)
                .hasMessageStartingWith(
                        "Сопственикот на SK 1234 AB не може да се смени додека возилото е во сервисот: налог од ");
        assertThat(golf.getOwner()).isSameAs(this.ana);

        assertThat(this.service.changeOwner(20L, new OwnerChangeDto(10L)).owner().id()).isEqualTo(10L);
    }

    @Test
    void deactivate_ofABookedCar_isRefused_namingTheBooking() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        givenBooked(golf, "2026-12-28T09:00");

        assertThatThrownBy(() -> this.service.deactivate(20L))
                .isInstanceOfSatisfying(VehicleHasUnfinishedWorkException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("VEHICLE_BOOKED");
                    assertThat(ex.getField()).isNull();
                    assertThat(ex.getMessage()).isEqualTo("Возилото SK 1234 AB не може да се деактивира додека има "
                            + "закажан термин: 28.12.2026 во 09:00 (Зимски гуми). "
                            + "Прво откажете го терминот или, ако поминал, означете „Не се појави“.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("vehicleId", 20L, "plate", "SK 1234 AB",
                            "workOrderId", 100L, "status", WorkOrderStatus.BOOKED, "inShopCount", 0,
                            "bookingCount", 1));
                });
        assertThat(golf.isActive()).isTrue();
    }

    /** The jobs come first, so the error is the one for a car in the shop, and its details are the newest job's. */
    @Test
    void deactivate_ofACarInTheShop_thatIsBookedToo_isRefused_listingTheJobsAndThenTheBookings() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        givenInTheShop(golf);
        givenBooked(golf, "2026-12-28T09:00", "2027-01-15T10:00");

        assertThatThrownBy(() -> this.service.deactivate(20L))
                .isInstanceOfSatisfying(VehicleHasUnfinishedWorkException.class, ex -> {
                    assertThat(ex.getCode()).isEqualTo("VEHICLE_IN_SHOP");
                    assertThat(ex.getMessage()).endsWith("Прво завршете ги или откажете ги налозите. "
                            + "Има и закажани термини: 28.12.2026 во 09:00 (Зимски гуми); "
                            + "15.01.2027 во 10:00 (Зимски гуми). "
                            + "Прво откажете ги термините или, ако поминале, означете „Не се појави“.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("vehicleId", 20L, "plate", "SK 1234 AB",
                            "workOrderId", 2L, "status", WorkOrderStatus.OPEN, "inShopCount", 2, "bookingCount", 2));
                });
    }

    @Test
    void changeOwner_ofABookedCar_isRefused_unlessItIsTheCurrentOwnerAgain() {
        Vehicle golf = vehicle(20L, "SK 1234 AB", this.ana, true);
        givenBooked(golf, "2026-12-28T09:00");
        when(this.customerRepository.findById(10L)).thenReturn(Optional.of(this.ana));

        assertThatThrownBy(() -> this.service.changeOwner(20L, new OwnerChangeDto(12L)))
                .isInstanceOfSatisfying(VehicleHasUnfinishedWorkException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("VEHICLE_BOOKED"))
                .hasMessage("Сопственикот на SK 1234 AB не може да се смени додека возилото има закажан термин: "
                        + "28.12.2026 во 09:00 (Зимски гуми). "
                        + "Прво откажете го терминот или, ако поминал, означете „Не се појави“.");
        assertThat(golf.getOwner()).isSameAs(this.ana);

        assertThat(this.service.changeOwner(20L, new OwnerChangeDto(10L)).owner().id()).isEqualTo(10L);
    }

    @Test
    void theVehiclesForAWorkOrder_withAnySort_areRefused() {
        assertThatThrownBy(() -> this.service.findForWorkOrder("sk", PageRequest.of(0, 20, Sort.by("plate"))))
                .isInstanceOfSatisfying(SortNotSupportedException.class,
                        ex -> assertThat(ex.getDetails()).containsEntry("sort", "plate"));
    }

    @Test
    void anUnknownVehicle_isNotFound() {
        when(this.vehicleRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> this.service.findById(404L)).isInstanceOf(VehicleNotFoundException.class);
        assertThatThrownBy(() -> this.service.edit(404L, newVehicle("SK 777 XY", null, 2015).fields()))
                .isInstanceOf(VehicleNotFoundException.class);
        assertThatThrownBy(() -> this.service.changeOwner(404L, new OwnerChangeDto(10L)))
                .isInstanceOf(VehicleNotFoundException.class);
        assertThatThrownBy(() -> this.service.delete(404L)).isInstanceOf(VehicleNotFoundException.class);
        assertThatThrownBy(() -> this.service.deactivate(404L)).isInstanceOf(VehicleNotFoundException.class);
        assertThatThrownBy(() -> this.service.reactivate(404L))
                .isInstanceOfSatisfying(VehicleNotFoundException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("VEHICLE_NOT_FOUND");
                });
    }

    @Test
    void list_withASortFieldItDoesNotOffer_isRefused() {
        for (String field : new String[]{"id", "vin", "notes", "plateKey", "fuelType"}) {
            assertThatThrownBy(() -> this.service.findAll(null, false, PageRequest.of(0, 20, Sort.by(field))))
                    .as(field)
                    .isInstanceOfSatisfying(SortNotSupportedException.class,
                            ex -> assertThat(ex.getDetails()).containsEntry("sort", field));
        }
    }

    @Test
    void list_withoutASort_isByPlateWithoutSpacesAndDashes() {
        assertThat(sortUsedFor(Sort.unsorted())).isEqualTo(Sort.by("plateKey", "id"));
        assertThat(sortUsedFor(Sort.by("plate"))).isEqualTo(Sort.by("plateKey", "id"));
    }

    @Test
    void list_byOwner_isByTheOwnersLastNameThenFirstName_thenByPlate() {
        assertThat(sortUsedFor(Sort.by(Sort.Order.desc("owner")))).isEqualTo(Sort.by(
                Sort.Order.desc("owner.lastName"), Sort.Order.desc("owner.firstName"), Sort.Order.asc("plateKey"),
                Sort.Order.asc("id")));
    }

    @Test
    void list_byMakeModelOrYear_addsThePlateAfterIt() {
        assertThat(sortUsedFor(Sort.by("make"))).isEqualTo(Sort.by("make.name", "plateKey", "id"));
        assertThat(sortUsedFor(Sort.by("model"))).isEqualTo(Sort.by("model", "plateKey", "id"));
        assertThat(sortUsedFor(Sort.by(Sort.Order.desc("year")))).isEqualTo(
                Sort.by(Sort.Order.desc("year"), Sort.Order.asc("plateKey"), Sort.Order.asc("id")));
    }

    @Test
    void search_looksForThePlateKeyAndTheOwnersName() {
        stubSearch();
        this.service.findAll(" sk 1234-ab ", false, PageRequest.of(0, 20));

        verify(this.vehicleRepository).search(eq("%SK1234AB%"), eq("%sk 1234-ab%"), eq(false), any());
    }

    @Test
    void search_matchesPercentUnderscoreAndExclamationAsTyped() {
        stubSearch();
        this.service.findAll("5%_!", true, PageRequest.of(0, 20));

        verify(this.vehicleRepository).search(eq("%5!%!_!!%"), eq("%5!%!_!!%"), eq(true), any());
    }

    @Test
    void lookup_withAnySort_isRefused() {
        for (Sort sort : new Sort[]{Sort.by("plate"), Sort.by(Sort.Order.desc("year")), Sort.by("plateKey")}) {
            assertThatThrownBy(() -> this.service.lookup("sk1234", false, PageRequest.of(0, 20, sort)))
                    .isInstanceOfSatisfying(SortNotSupportedException.class,
                            ex -> assertThat(ex.getCode()).isEqualTo("SORT_NOT_SUPPORTED"));
        }
        verifyNoInteractions(this.vehicleRepository);
    }

    @Test
    void lookup_withAnEmptyOrDashesOnlyText_givesAnEmptyPage_withoutAskingTheDatabase() {
        for (String empty : new String[]{null, "", "   ", " - - "}) {
            Page<VehicleLookupResponse> page = this.service.lookup(empty, false, PageRequest.of(0, 20));
            assertThat(page.getContent()).isEmpty();
            assertThat(page.getTotalElements()).isZero();
        }
        verifyNoInteractions(this.vehicleRepository);
    }

    @Test
    void lookup_searchesThePlateKey_20PerPage_sortedByPlateThenId() {
        when(this.vehicleRepository.lookup(anyString(), anyBoolean(), any())).thenReturn(Page.empty());

        this.service.lookup("sk 1234-a", true, PageRequest.of(1, 20));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(this.vehicleRepository).lookup(eq("%SK1234A%"), eq(true), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(20);
        assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by("plateKey", "id"));
    }

    @Test
    void lookup_matchesPercentUnderscoreAndExclamationAsTyped() {
        when(this.vehicleRepository.lookup(anyString(), anyBoolean(), any())).thenReturn(Page.empty());

        this.service.lookup("5%_!", false, PageRequest.of(0, 20));

        verify(this.vehicleRepository).lookup(eq("%5!%!_!!%"), eq(false), any());
    }

    @Test
    void lookupResult_hasTheVehiclesOwnFields_withoutOwnerOrNotes() {
        assertThat(Arrays.stream(VehicleLookupResponse.class.getRecordComponents()).map(RecordComponent::getName))
                .containsExactly("id", "plate", "make", "model", "year", "vin", "fuelType", "active");
    }

    private VehicleServiceImpl serviceAt(Instant now) {
        return new VehicleServiceImpl(this.vehicleRepository, this.makeRepository, this.customerRepository,
                this.workOrderRepository, Clock.fixed(now, SKOPJE));
    }

    /** The owner and Volkswagen exist, and saving returns the vehicle as saved. */
    private void givenAddingFor(Customer owner) {
        when(this.customerRepository.findById(owner.getId())).thenReturn(Optional.of(owner));
        when(this.makeRepository.findById(1L)).thenReturn(Optional.of(this.volkswagen));
        when(this.vehicleRepository.save(any(Vehicle.class))).thenAnswer(call -> call.getArgument(0));
    }

    /** The car came in yesterday, and an old job of an earlier visit is reopened next to that one. */
    private void givenInTheShop(Vehicle car) {
        WorkOrder reopened = new WorkOrder(car, car.getOwner(), WorkOrderStatus.IN_PROGRESS, "Редовен сервис");
        reopened.setId(1L);
        WorkOrder newest = new WorkOrder(car, car.getOwner(), WorkOrderStatus.OPEN, "Не работи климата");
        newest.setId(2L);
        when(this.vehicleRepository.findByIdForUpdate(car.getId())).thenReturn(Optional.of(car));
        when(this.workOrderRepository.findArrivalsByVehicle(car, WorkOrderStatus.IN_SHOP)).thenReturn(List.of(
                new WorkOrderStatusChange(newest, null, WorkOrderStatus.OPEN, new User(),
                        Instant.parse("2026-12-16T08:00:00Z")),
                new WorkOrderStatusChange(reopened, null, WorkOrderStatus.OPEN, new User(),
                        Instant.parse("2026-11-02T08:00:00Z"))));
    }

    /** The car has an open booking for tyres at each of these times; the first one has the id 100. */
    private void givenBooked(Vehicle car, String... earliestFirst) {
        List<WorkOrder> bookings = new ArrayList<>();
        for (String time : earliestFirst) {
            WorkOrder booking = new WorkOrder(car, car.getOwner(), WorkOrderStatus.BOOKED, "Зимски гуми");
            booking.setId(100L + bookings.size());
            booking.setScheduledAt(LocalDateTime.parse(time));
            bookings.add(booking);
        }
        when(this.vehicleRepository.findByIdForUpdate(car.getId())).thenReturn(Optional.of(car));
        when(this.workOrderRepository.findOpenBookingsByVehicle(car)).thenReturn(bookings);
    }

    private void stubSearch() {
        when(this.vehicleRepository.search(anyString(), anyString(), anyBoolean(), any())).thenReturn(Page.empty());
    }

    /** The order the service asks the database for, when the request asks for this one. */
    private Sort sortUsedFor(Sort requested) {
        stubSearch();
        this.service.findAll(null, false, PageRequest.of(0, 20, requested));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(this.vehicleRepository).search(anyString(), anyString(), anyBoolean(), pageable.capture());
        clearInvocations(this.vehicleRepository);
        return pageable.getValue().getSort();
    }

    private NewVehicleDto newVehicle(String plate, String vin, int year) {
        return new NewVehicleDto(this.ana.getId(), plate, 1L, "Golf", year, vin, null, null);
    }

    private Vehicle vehicle(Long id, String plate, Customer owner, boolean active) {
        Vehicle vehicle = new Vehicle(plate, plate.replaceAll("[ -]", ""), this.volkswagen, "Golf", 2015, owner);
        vehicle.setId(id);
        vehicle.setActive(active);
        return vehicle;
    }

    private static Make make(Long id, String name) {
        Make make = new Make(name);
        make.setId(id);
        return make;
    }

    private static Customer customer(Long id, String firstName, String lastName, boolean active) {
        Customer customer = new Customer(firstName, lastName, "+38970000000");
        customer.setId(id);
        customer.setActive(active);
        return customer;
    }
}
