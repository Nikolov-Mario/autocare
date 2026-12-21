package mk.ukim.finki.autocare.repository;

import jakarta.persistence.LockModeType;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    /**
     * The vehicle, locked until the transaction ends, so the same car can't come into the shop twice at the same
     * moment, or come in while it's being deactivated, deleted or moved to another owner: the second one waits here.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicle v where v.id = :id")
    Optional<Vehicle> findByIdForUpdate(Long id);

    /** The vehicle with this plate key, deactivated ones included, for example "SK1234AB". */
    Optional<Vehicle> findByPlateKey(String plateKey);

    /** Another vehicle with this plate key, deactivated ones included. */
    Optional<Vehicle> findByPlateKeyAndIdNot(String plateKey, Long id);

    /** The vehicle with this VIN, deactivated ones included; pass a normalised VIN. */
    Optional<Vehicle> findByVin(String vin);

    /** Another vehicle with this VIN, deactivated ones included; pass a normalised VIN. */
    Optional<Vehicle> findByVinAndIdNot(String vin, Long id);

    /**
     * The admin's vehicles list, each vehicle with its make and owner. The patterns are LIKE patterns with
     * {@code !} as the escape character; {@code "%%"} matches every vehicle.
     *
     * @param platePattern    matched against the plate key, for example {@code "%SK1234%"}
     * @param namePattern     matched against the owner's "first last" and "last first", ignoring upper/lower case
     * @param includeInactive {@code false}: active vehicles only; {@code true}: inactive ones too.
     *                        The owner's own state doesn't matter.
     */
    @EntityGraph(attributePaths = {"make", "owner"})
    @Query("""
            select v from Vehicle v
            where (v.active = true or :includeInactive = true)
              and (v.plateKey like :platePattern escape '!'
                or lower(concat(v.owner.firstName, ' ', v.owner.lastName)) like lower(:namePattern) escape '!'
                or lower(concat(v.owner.lastName, ' ', v.owner.firstName)) like lower(:namePattern) escape '!')""")
    Page<Vehicle> search(String platePattern, String namePattern, boolean includeInactive, Pageable pageable);

    /**
     * The plate lookup, each vehicle with its make. The owner isn't loaded: the lookup never shows it.
     *
     * @param platePattern    a LIKE pattern with {@code !} as the escape character, matched against the plate key,
     *                        for example {@code "%SK1234%"}
     * @param includeInactive {@code false}: active vehicles only; {@code true}: inactive ones too.
     *                        The owner's own state doesn't matter.
     */
    @EntityGraph(attributePaths = "make")
    @Query("""
            select v from Vehicle v
            where (v.active = true or :includeInactive = true)
              and v.plateKey like :platePattern escape '!'""")
    Page<Vehicle> lookup(String platePattern, boolean includeInactive, Pageable pageable);

    /**
     * The vehicles a work order can be opened for: active, with an active owner. The patterns are the same as in
     * {@link #search}.
     */
    @EntityGraph(attributePaths = {"make", "owner"})
    @Query("""
            select v from Vehicle v
            where v.active = true and v.owner.active = true
              and (v.plateKey like :platePattern escape '!'
                or lower(concat(v.owner.firstName, ' ', v.owner.lastName)) like lower(:namePattern) escape '!'
                or lower(concat(v.owner.lastName, ' ', v.owner.firstName)) like lower(:namePattern) escape '!')""")
    Page<Vehicle> searchForWorkOrder(String platePattern, String namePattern, Pageable pageable);

    /** Which of these vehicles have a work order in one of these statuses. */
    @Query("select distinct w.vehicle.id from WorkOrder w where w.vehicle.id in :vehicleIds and w.status in :statuses")
    Set<Long> findIdsWithWorkOrderIn(Collection<Long> vehicleIds, Collection<WorkOrderStatus> statuses);
}
