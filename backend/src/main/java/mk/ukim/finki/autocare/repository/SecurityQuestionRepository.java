package mk.ukim.finki.autocare.repository;

import mk.ukim.finki.autocare.model.SecurityQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SecurityQuestionRepository extends JpaRepository<SecurityQuestion, Long> {

    /** The preset list in the order it was seeded. */
    List<SecurityQuestion> findAllByOrderByIdAsc();
}
