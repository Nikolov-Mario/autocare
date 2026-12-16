package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.dto.CustomerDetailResponse;
import mk.ukim.finki.autocare.model.dto.CustomerDto;
import mk.ukim.finki.autocare.model.dto.CustomerResponse;
import mk.ukim.finki.autocare.model.dto.CustomerVehicleResponse;
import mk.ukim.finki.autocare.model.exceptions.CustomerInUseException;
import mk.ukim.finki.autocare.model.exceptions.CustomerNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.PhoneAlreadyExistsException;
import mk.ukim.finki.autocare.model.exceptions.SortNotSupportedException;
import mk.ukim.finki.autocare.model.validation.PhoneRules;
import mk.ukim.finki.autocare.repository.CustomerRepository;
import mk.ukim.finki.autocare.repository.CustomerRepository.VehicleCount;
import mk.ukim.finki.autocare.service.CustomerService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CustomerServiceImpl implements CustomerService {

    /** The fields the list can be sorted by. */
    private static final Set<String> SORT_FIELDS = Set.of("lastName", "firstName", "phone", "email");

    /** The default order, also added after a chosen field so the order is always the same. */
    private static final List<String> DEFAULT_ORDER = List.of("lastName", "firstName", "id");

    private final CustomerRepository customerRepository;

    public CustomerServiceImpl(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerResponse> findAll(String search, boolean includeInactive, Pageable pageable) {
        Pageable ordered = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), order(pageable.getSort()));
        String text = search == null ? "" : collapseSpaces(search);
        String phone = PhoneRules.searchText(text);
        Page<Customer> customers = this.customerRepository.search(containsPattern(text), phone != null,
                phone == null ? "" : containsPattern(phone), includeInactive, ordered);

        List<Long> ids = customers.map(Customer::getId).getContent();
        Map<Long, Long> vehicleCounts = ids.isEmpty() ? Map.of()
                : this.customerRepository.countVehiclesByOwner(ids).stream()
                .collect(Collectors.toMap(VehicleCount::getCustomerId, VehicleCount::getVehicleCount));
        return customers.map(customer -> CustomerResponse.from(customer, vehicleCounts.getOrDefault(customer.getId(), 0L)));
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerDetailResponse findById(Long id) {
        Customer customer = getCustomer(id);
        List<CustomerVehicleResponse> vehicles = this.customerRepository.findVehicles(id).stream()
                .map(CustomerVehicleResponse::from)
                .toList();
        return CustomerDetailResponse.from(customer, vehicles);
    }

    @Override
    @Transactional
    public CustomerResponse add(CustomerDto dto) {
        String phone = PhoneRules.normalize(dto.phone());
        this.customerRepository.findByPhone(phone).ifPresent(existing -> {
            throw new PhoneAlreadyExistsException(existing);
        });
        Customer customer = new Customer();
        apply(customer, dto, phone);
        return CustomerResponse.from(this.customerRepository.save(customer), 0);
    }

    @Override
    @Transactional
    public CustomerResponse edit(Long id, CustomerDto dto) {
        Customer customer = getCustomer(id);
        String phone = PhoneRules.normalize(dto.phone());
        this.customerRepository.findByPhoneAndIdNot(phone, id).ifPresent(existing -> {
            throw new PhoneAlreadyExistsException(existing);
        });
        apply(customer, dto, phone);
        return CustomerResponse.from(customer, this.customerRepository.countVehicles(id));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Customer customer = getCustomer(id);
        long vehicleCount = this.customerRepository.countVehicles(id);
        if (vehicleCount > 0) {
            throw new CustomerInUseException(customer, vehicleCount);
        }
        this.customerRepository.delete(customer);
    }

    @Override
    @Transactional
    public CustomerResponse deactivate(Long id) {
        Customer customer = getCustomer(id);
        customer.setActive(false);
        return CustomerResponse.from(customer, this.customerRepository.countVehicles(id));
    }

    @Override
    @Transactional
    public CustomerResponse reactivate(Long id) {
        Customer customer = getCustomer(id);
        customer.setActive(true);
        return CustomerResponse.from(customer, this.customerRepository.countVehicles(id));
    }

    private Customer getCustomer(Long id) {
        return this.customerRepository.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }

    private static void apply(Customer customer, CustomerDto dto, String normalizedPhone) {
        customer.setFirstName(collapseSpaces(dto.firstName()));
        customer.setLastName(collapseSpaces(dto.lastName()));
        customer.setPhone(normalizedPhone);
        customer.setEmail(emptyToNull(dto.email()));
        customer.setAddress(emptyToNull(dto.address()));
        customer.setNotes(emptyToNull(dto.notes()));
    }

    /**
     * The requested order, refused if it uses a field the list doesn't offer, followed by the default order.
     * Empty emails come last either way.
     */
    private static Sort order(Sort requested) {
        List<Sort.Order> orders = new ArrayList<>();
        for (Sort.Order order : requested) {
            if (!SORT_FIELDS.contains(order.getProperty())) {
                throw new SortNotSupportedException(order.getProperty());
            }
            orders.add(order.nullsLast());
        }
        for (String property : DEFAULT_ORDER) {
            if (orders.stream().noneMatch(order -> order.getProperty().equals(property))) {
                orders.add(Sort.Order.asc(property));
            }
        }
        return Sort.by(orders);
    }

    /** A LIKE pattern that finds the text anywhere, with {@code !} as the escape character: "50%" → "%50!%%". */
    private static String containsPattern(String text) {
        String escaped = text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }

    /** "  Ана   Петровска " → "Ана Петровска" */
    private static String collapseSpaces(String text) {
        return text.strip().replaceAll("\\s+", " ");
    }

    /** Spaces at the ends removed; an empty value is saved as empty ({@code NULL}). */
    private static String emptyToNull(String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }
}
