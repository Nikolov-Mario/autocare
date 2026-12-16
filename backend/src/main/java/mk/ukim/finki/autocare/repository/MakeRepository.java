package mk.ukim.finki.autocare.repository;

import mk.ukim.finki.autocare.model.Make;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MakeRepository extends JpaRepository<Make, Long> {

    /** A make with this name, ignoring upper/lower case; pass a normalised name. */
    Optional<Make> findFirstByNameIgnoreCase(String name);

    /** Another make with this name, ignoring upper/lower case; pass a normalised name. */
    Optional<Make> findFirstByNameIgnoreCaseAndIdNot(String name, Long id);

    /** Every make, sorted by name, each with the number of vehicles that use it (deactivated ones included). */
    @Query("""
            select m.id as id, m.name as name, count(v.id) as vehicleCount
            from Make m left join Vehicle v on v.make = m
            group by m.id, m.name
            order by m.name, m.id""")
    List<MakeUsage> findAllWithVehicleCount();

    /** How many vehicles use the make, deactivated ones included. */
    @Query("select count(v) from Vehicle v where v.make.id = :makeId")
    long countVehicles(Long makeId);

    /** One row of {@link #findAllWithVehicleCount()}. */
    interface MakeUsage {

        Long getId();

        String getName();

        long getVehicleCount();
    }
}
