package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.CustomerDetailResponse;
import mk.ukim.finki.autocare.model.dto.CustomerDto;
import mk.ukim.finki.autocare.model.dto.CustomerResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * The shop's customers. The phone is stored normalised ("070 123 456" → "+38970123456"), and no two customers
 * share it, deactivated ones included.
 */
public interface CustomerService {

    /**
     * The customers list.
     *
     * @param search          part of the full name in either order, ignoring upper/lower case, or part of the phone
     *                        read like the form ("070123" finds "+38970123456"); empty for everyone
     * @param includeInactive {@code false}: active customers only; {@code true}: inactive ones too
     * @param pageable        the page; sorted by last name, then first name, unless the request sorts by
     *                        {@code lastName}, {@code firstName}, {@code phone} or {@code email}
     */
    Page<CustomerResponse> findAll(String search, boolean includeInactive, Pageable pageable);

    /** A customer with all the vehicles they own, deactivated ones included. */
    CustomerDetailResponse findById(Long id);

    CustomerResponse add(CustomerDto dto);

    CustomerResponse edit(Long id, CustomerDto dto);

    /**
     * Deletes a customer who owns no vehicles, deactivated ones included, and has no work orders, cancelled ones
     * included.
     */
    void delete(Long id);

    /**
     * Hides the customer from lists; works for any customer, used or not, who has no car in the shop and no open
     * booking.
     */
    CustomerResponse deactivate(Long id);

    CustomerResponse reactivate(Long id);
}
