package mk.ukim.finki.autocare.repository;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.enumerations.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /** Usernames are stored in lower case; pass a normalised username. */
    Optional<User> findByUsername(String username);

    Optional<User> findFirstByRole(Role role);

    boolean existsByRole(Role role);

    long countByRole(Role role);

    boolean existsByUsername(String username);

    boolean existsByUsernameAndIdNot(String username, Long id);

    /** The users list search: part of the name or of the username, ignoring case. */
    Page<User> findByNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(String name, String username,
                                                                           Pageable pageable);

    /** Everyone who can log in, so everyone who can be given work. */
    List<User> findByActiveTrue(Sort sort);
}
