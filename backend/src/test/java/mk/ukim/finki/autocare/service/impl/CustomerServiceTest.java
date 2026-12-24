package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.dto.CustomerDto;
import mk.ukim.finki.autocare.model.dto.CustomerResponse;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.model.exceptions.CustomerHasUnfinishedWorkException;
import mk.ukim.finki.autocare.model.exceptions.CustomerInUseException;
import mk.ukim.finki.autocare.model.exceptions.CustomerNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.PhoneAlreadyExistsException;
import mk.ukim.finki.autocare.model.exceptions.SortNotSupportedException;
import mk.ukim.finki.autocare.repository.CustomerRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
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
import static org.mockito.Mockito.when;

/**
 * The customer rules in the service: the phone is stored normalised and unique, deactivated customers included;
 * only a customer without vehicles and work orders can be deleted, while owning some doesn't stop a deactivation, but a
 * car in the shop does; the list's search, order and sort fields.
 */
@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private WorkOrderRepository workOrderRepository;

    private CustomerServiceImpl service;

    @BeforeEach
    void setUp() {
        this.service = new CustomerServiceImpl(this.customerRepository, this.workOrderRepository,
                Clock.systemUTC());
    }

    @Test
    void add_storesThePhoneNormalised_andTidiesTheFields() {
        when(this.customerRepository.findByPhone("+38970123456")).thenReturn(Optional.empty());
        when(this.customerRepository.save(any(Customer.class))).thenAnswer(call -> call.getArgument(0));

        CustomerResponse saved = this.service.add(new CustomerDto("  Ана ", " Петровска   Николовска ", "070 123 456",
                " Ana.P@Mail.mk ", "   ", ""));

        assertThat(saved.firstName()).isEqualTo("Ана");
        assertThat(saved.lastName()).isEqualTo("Петровска Николовска");
        assertThat(saved.phone()).isEqualTo("+38970123456");
        assertThat(saved.email()).isEqualTo("Ana.P@Mail.mk");
        assertThat(saved.address()).isNull();
        assertThat(saved.notes()).isNull();
        assertThat(saved.active()).isTrue();
        assertThat(saved.vehicleCount()).isZero();
    }

    @Test
    void add_withAPhoneAnActiveCustomerHas_isRefused_namingThem() {
        when(this.customerRepository.findByPhone("+38970123456"))
                .thenReturn(Optional.of(customer(7L, "Ана", "Петровска", true)));

        assertThatThrownBy(() -> this.service.add(dto("070/123-456")))
                .isInstanceOfSatisfying(PhoneAlreadyExistsException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("PHONE_ALREADY_EXISTS");
                    assertThat(ex.getField()).isEqualTo("phone");
                    assertThat(ex.getMessage()).isEqualTo("Клиентот Ана Петровска веќе го има овој телефонски број.");
                    assertThat(ex.getDetails())
                            .isEqualTo(Map.of("customerId", 7L, "inactive", false, "name", "Ана Петровска"));
                });
        verify(this.customerRepository, never()).save(any());
    }

    @Test
    void add_withAPhoneAnInactiveCustomerHas_isRefused_offeringToReactivate() {
        when(this.customerRepository.findByPhone("+38971555444"))
                .thenReturn(Optional.of(customer(9L, "Игор", "Стојанов", false)));

        assertThatThrownBy(() -> this.service.add(dto("+389 71 555 444")))
                .isInstanceOfSatisfying(PhoneAlreadyExistsException.class, ex -> {
                    assertThat(ex.getMessage()).isEqualTo("Неактивниот клиент Игор Стојанов веќе го има овој "
                            + "телефонски број. Можете повторно да го активирате.");
                    assertThat(ex.getDetails()).containsEntry("customerId", 9L).containsEntry("inactive", true);
                });
        verify(this.customerRepository, never()).save(any());
    }

    @Test
    void edit_keepingItsOwnPhone_isAllowed() {
        Customer existing = customer(5L, "Стар", "Запис", true);
        existing.setPhone("+38970999001");
        when(this.customerRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(this.customerRepository.findByPhoneAndIdNot("+38970999001", 5L)).thenReturn(Optional.empty());
        when(this.customerRepository.countVehicles(5L)).thenReturn(2L);

        CustomerResponse edited = this.service.edit(5L, new CustomerDto("Нов", "Запис", "070 999 001", null, null, null));

        assertThat(edited.firstName()).isEqualTo("Нов");
        assertThat(edited.phone()).isEqualTo("+38970999001");
        assertThat(edited.vehicleCount()).isEqualTo(2);
        verify(this.customerRepository, never()).findByPhone(anyString());
    }

    @Test
    void edit_toAnotherCustomersPhone_isRefused_andChangesNothing() {
        Customer edited = customer(5L, "Стар", "Запис", true);
        edited.setPhone("+38970999001");
        when(this.customerRepository.findById(5L)).thenReturn(Optional.of(edited));
        when(this.customerRepository.findByPhoneAndIdNot("+38970123456", 5L))
                .thenReturn(Optional.of(customer(7L, "Ана", "Петровска", true)));

        assertThatThrownBy(() -> this.service.edit(5L, new CustomerDto("Нов", "Запис", "070 123 456", null, null, null)))
                .isInstanceOf(PhoneAlreadyExistsException.class);
        assertThat(edited.getFirstName()).isEqualTo("Стар");
        assertThat(edited.getPhone()).isEqualTo("+38970999001");
    }

    @Test
    void delete_ofACustomerWithVehicles_isRefused_sayingHowMany() {
        Customer zoran = customer(3L, "Зоран", "Димовски", true);
        when(this.customerRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(zoran));
        when(this.customerRepository.countVehicles(3L)).thenReturn(4L);

        assertThatThrownBy(() -> this.service.delete(3L))
                .isInstanceOfSatisfying(CustomerInUseException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("CUSTOMER_IN_USE");
                    assertThat(ex.getMessage()).isEqualTo(
                            "Клиентот Зоран Димовски не може да се избрише: има 4 возила. Можете да го деактивирате.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("customerId", 3L, "vehicleCount", 4L,
                            "workOrderCount", 0L));
                });
        verify(this.customerRepository, never()).delete(any());
    }

    @Test
    void delete_ofACustomerWithOneVehicle_isRefused_inTheSingular() {
        when(this.customerRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(customer(3L, "Зоран", "Димовски", true)));
        when(this.customerRepository.countVehicles(3L)).thenReturn(1L);

        assertThatThrownBy(() -> this.service.delete(3L))
                .hasMessageContaining("има едно возило");
    }

    @Test
    void delete_ofACustomerWithWorkOrders_isRefused_sayingHowMany_alsoWithoutAnyVehicle() {
        Customer zoran = customer(3L, "Зоран", "Димовски", true);
        when(this.customerRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(zoran));
        when(this.workOrderRepository.countByCustomer(zoran)).thenReturn(5L);

        assertThatThrownBy(() -> this.service.delete(3L))
                .isInstanceOfSatisfying(CustomerInUseException.class, ex -> {
                    assertThat(ex.getMessage()).isEqualTo("Клиентот Зоран Димовски не може да се избрише: "
                            + "има 5 сервисни налози. Можете да го деактивирате.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("customerId", 3L, "vehicleCount", 0L,
                            "workOrderCount", 5L));
                });

        when(this.customerRepository.countVehicles(3L)).thenReturn(2L);
        assertThatThrownBy(() -> this.service.delete(3L)).hasMessageContaining("има 2 возила и 5 сервисни налози.");
        verify(this.customerRepository, never()).delete(any());
    }

    @Test
    void delete_ofACustomerWithoutVehicles_deletesThem() {
        Customer unused = customer(4L, "Без", "Возила", true);
        when(this.customerRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(unused));
        when(this.customerRepository.countVehicles(4L)).thenReturn(0L);

        this.service.delete(4L);

        verify(this.customerRepository).delete(unused);
    }

    @Test
    void deactivate_worksForACustomerWithVehicles() {
        Customer zoran = customer(3L, "Зоран", "Димовски", true);
        when(this.customerRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(zoran));
        when(this.customerRepository.countVehicles(3L)).thenReturn(4L);

        CustomerResponse response = this.service.deactivate(3L);

        assertThat(zoran.isActive()).isFalse();
        assertThat(response.active()).isFalse();
        assertThat(response.vehicleCount()).isEqualTo(4);
    }

    @Test
    void deactivate_whileACarIsInTheShopForThem_isRefused_namingIt_andTheyStayActive() {
        Customer zoran = customer(3L, "Зоран", "Димовски", true);
        when(this.customerRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(zoran));
        Vehicle punto = new Vehicle("KU 2202 AD", "KU2202AD", new Make("Fiat"), "Punto", 2009, zoran);
        punto.setId(20L);
        WorkOrder job = new WorkOrder(punto, zoran, WorkOrderStatus.IN_PROGRESS, "Не работи климата");
        job.setId(1L);
        when(this.workOrderRepository.findArrivalsByCustomer(zoran, WorkOrderStatus.IN_SHOP)).thenReturn(List.of(
                new WorkOrderStatusChange(job, null, WorkOrderStatus.OPEN, new User(),
                        Instant.parse("2026-12-19T08:00:00Z"))));

        assertThatThrownBy(() -> this.service.deactivate(3L))
                .isInstanceOfSatisfying(CustomerHasUnfinishedWorkException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("CUSTOMER_VEHICLE_IN_SHOP");
                    assertThat(ex.getMessage()).isEqualTo("Клиентот Зоран Димовски не може да се деактивира додека има "
                            + "возило во сервисот: KU 2202 AD, налог од 19.12.2026, „Во тек“ (Не работи климата). "
                            + "Прво завршете го или откажете го налогот.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("customerId", 3L, "name", "Зоран Димовски",
                            "vehicleId", 20L, "plate", "KU 2202 AD", "workOrderId", 1L,
                            "status", WorkOrderStatus.IN_PROGRESS, "inShopCount", 1, "bookingCount", 0));
                });
        assertThat(zoran.isActive()).isTrue();
    }

    @Test
    void deactivate_whileTheyHaveAnOpenBooking_isRefused_namingItWithItsPlate_andTheyStayActive() {
        Customer zoran = customer(3L, "Зоран", "Димовски", true);
        when(this.customerRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(zoran));
        Vehicle punto = new Vehicle("KU 2202 AD", "KU2202AD", new Make("Fiat"), "Punto", 2009, zoran);
        punto.setId(20L);
        WorkOrder booking = new WorkOrder(punto, zoran, WorkOrderStatus.BOOKED, "Зимски гуми");
        booking.setId(1L);
        booking.setScheduledAt(LocalDateTime.parse("2026-12-28T09:00"));
        when(this.workOrderRepository.findOpenBookingsByCustomer(zoran)).thenReturn(List.of(booking));

        assertThatThrownBy(() -> this.service.deactivate(3L))
                .isInstanceOfSatisfying(CustomerHasUnfinishedWorkException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getCode()).isEqualTo("CUSTOMER_VEHICLE_BOOKED");
                    assertThat(ex.getMessage()).isEqualTo("Клиентот Зоран Димовски не може да се деактивира додека има "
                            + "закажан термин: KU 2202 AD, 28.12.2026 во 09:00 (Зимски гуми). "
                            + "Прво откажете го терминот или, ако поминал, означете „Не се појави“.");
                    assertThat(ex.getDetails()).isEqualTo(Map.of("customerId", 3L, "name", "Зоран Димовски",
                            "vehicleId", 20L, "plate", "KU 2202 AD", "workOrderId", 1L,
                            "status", WorkOrderStatus.BOOKED, "inShopCount", 0, "bookingCount", 1));
                });
        assertThat(zoran.isActive()).isTrue();
    }

    @Test
    void reactivate_makesTheCustomerActiveAgain() {
        Customer igor = customer(9L, "Игор", "Стојанов", false);
        when(this.customerRepository.findById(9L)).thenReturn(Optional.of(igor));

        assertThat(this.service.reactivate(9L).active()).isTrue();
        assertThat(igor.isActive()).isTrue();
    }

    @Test
    void anUnknownCustomer_isNotFound() {
        when(this.customerRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> this.service.findById(404L)).isInstanceOf(CustomerNotFoundException.class);
        assertThatThrownBy(() -> this.service.edit(404L, dto("070 999 002")))
                .isInstanceOf(CustomerNotFoundException.class);
        assertThatThrownBy(() -> this.service.delete(404L)).isInstanceOf(CustomerNotFoundException.class);
        assertThatThrownBy(() -> this.service.deactivate(404L)).isInstanceOf(CustomerNotFoundException.class);
        assertThatThrownBy(() -> this.service.reactivate(404L))
                .isInstanceOfSatisfying(CustomerNotFoundException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(ex.getCode()).isEqualTo("CUSTOMER_NOT_FOUND");
                });
    }

    @Test
    void list_withASortFieldItDoesNotOffer_isRefused() {
        for (String field : new String[]{"id", "notes", "address", "active"}) {
            assertThatThrownBy(() -> this.service.findAll(null, false, PageRequest.of(0, 20, Sort.by(field))))
                    .as(field)
                    .isInstanceOfSatisfying(SortNotSupportedException.class, ex -> {
                        assertThat(ex.getCode()).isEqualTo("SORT_NOT_SUPPORTED");
                        assertThat(ex.getDetails()).containsEntry("sort", field);
                    });
        }
    }

    @Test
    void list_withoutASort_isByLastNameThenFirstName() {
        assertThat(sortUsedFor(Sort.unsorted())).isEqualTo(
                Sort.by(Sort.Order.asc("lastName"), Sort.Order.asc("firstName"), Sort.Order.asc("id")));
    }

    @Test
    void list_sortedByAChosenField_addsTheDefaultOrderAfterIt_withEmptyValuesLast() {
        assertThat(sortUsedFor(Sort.by(Sort.Order.desc("email")))).isEqualTo(Sort.by(
                Sort.Order.desc("email").nullsLast(), Sort.Order.asc("lastName"), Sort.Order.asc("firstName"),
                Sort.Order.asc("id")));
        assertThat(sortUsedFor(Sort.by(Sort.Order.asc("firstName")))).isEqualTo(Sort.by(
                Sort.Order.asc("firstName").nullsLast(), Sort.Order.asc("lastName"), Sort.Order.asc("id")));
    }

    @Test
    void search_readsDigitsLikeThePhoneForm() {
        searchFor("070123");

        verify(this.customerRepository).search(eq("%070123%"), eq(true), eq("%+38970123%"), eq(false), any());
    }

    @Test
    void search_ofDigitsWithoutALeadingZero_looksAnywhereInThePhone() {
        searchFor("123 456");

        verify(this.customerRepository).search(eq("%123 456%"), eq(true), eq("%123456%"), eq(false), any());
    }

    @Test
    void search_withLettersAndDigits_searchesTheNamesOnly() {
        searchFor("Ана 070");

        verify(this.customerRepository).search(eq("%Ана 070%"), eq(false), eq(""), eq(false), any());
    }

    @Test
    void search_makesRunsOfSpacesOne() {
        searchFor("  Петровска    Ана ");

        verify(this.customerRepository).search(eq("%Петровска Ана%"), eq(false), eq(""), eq(false), any());
    }

    @Test
    void search_matchesPercentUnderscoreAndExclamationAsTyped() {
        searchFor("50%_!");

        verify(this.customerRepository).search(eq("%50!%!_!!%"), eq(false), eq(""), eq(false), any());
    }

    @Test
    void search_withoutText_matchesEveryone() {
        stubSearch();
        this.service.findAll(null, true, PageRequest.of(0, 20));

        verify(this.customerRepository).search(eq("%%"), eq(false), eq(""), eq(true), any());
    }

    private void stubSearch() {
        when(this.customerRepository.search(anyString(), anyBoolean(), anyString(), anyBoolean(), any()))
                .thenReturn(Page.empty());
    }

    private void searchFor(String text) {
        stubSearch();
        this.service.findAll(text, false, PageRequest.of(0, 20));
    }

    /** The order the service asks the database for, when the request asks for this one. */
    private Sort sortUsedFor(Sort requested) {
        stubSearch();
        this.service.findAll(null, false, PageRequest.of(0, 20, requested));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(this.customerRepository).search(anyString(), anyBoolean(), anyString(), anyBoolean(), pageable.capture());
        clearInvocations(this.customerRepository);
        return pageable.getValue().getSort();
    }

    private static CustomerDto dto(String phone) {
        return new CustomerDto("Нов", "Клиент", phone, null, null, null);
    }

    private static Customer customer(Long id, String firstName, String lastName, boolean active) {
        Customer customer = new Customer(firstName, lastName, "+38970000000");
        customer.setId(id);
        customer.setActive(active);
        return customer;
    }
}
