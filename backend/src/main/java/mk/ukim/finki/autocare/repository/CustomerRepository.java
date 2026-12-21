package mk.ukim.finki.autocare.repository;

import jakarta.persistence.LockModeType;
import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Vehicle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    /**
     * The customer, locked until the transaction ends, so a car can't come into the shop for them while they're being
     * deactivated: whichever comes second waits here.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.id = :id")
    Optional<Customer> findByIdForUpdate(Long id);

    /** The customer with this phone, deactivated ones included; pass a normalised phone. */
    Optional<Customer> findByPhone(String phone);

    /** Another customer with this phone, deactivated ones included; pass a normalised phone. */
    Optional<Customer> findByPhoneAndIdNot(String phone, Long id);

    /**
     * The customers list. The patterns are LIKE patterns with {@code !} as the escape character.
     *
     * @param namePattern     matched against "first last" and "last first", ignoring upper/lower case;
     *                        {@code "%"} matches every customer
     * @param searchPhone     whether to match the phone at all
     * @param phonePattern    matched against the stored phone, for example {@code "%+38970123%"}
     * @param includeInactive {@code false}: active customers only; {@code true}: inactive ones too
     */
    @Query("""
            select c from Customer c
            where (c.active = true or :includeInactive = true)
              and (lower(concat(c.firstName, ' ', c.lastName)) like lower(:namePattern) escape '!'
                or lower(concat(c.lastName, ' ', c.firstName)) like lower(:namePattern) escape '!'
                or (:searchPhone = true and c.phone like :phonePattern escape '!'))""")
    Page<Customer> search(String namePattern, boolean searchPhone, String phonePattern, boolean includeInactive,
                          Pageable pageable);

    /** Every vehicle the customer owns, deactivated ones included, sorted by plate, with its make. */
    @Query("""
            select v from Vehicle v join fetch v.make
            where v.owner.id = :customerId
            order by v.plateKey, v.id""")
    List<Vehicle> findVehicles(Long customerId);

    /** How many vehicles the customer owns, deactivated ones included. */
    @Query("select count(v) from Vehicle v where v.owner.id = :customerId")
    long countVehicles(Long customerId);

    /** How many vehicles each of these customers owns, deactivated ones included. Customers with none are left out. */
    @Query("""
            select v.owner.id as customerId, count(v) as vehicleCount
            from Vehicle v
            where v.owner.id in :customerIds
            group by v.owner.id""")
    List<VehicleCount> countVehiclesByOwner(Collection<Long> customerIds);

    /** One row of {@link #countVehiclesByOwner(Collection)}. */
    interface VehicleCount {

        Long getCustomerId();

        long getVehicleCount();
    }
}
