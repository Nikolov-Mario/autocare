package mk.ukim.finki.autocare.repository;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.enumerations.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByRole(Role role);

    long countByRole(Role role);
}
