package mk.ukim.finki.autocare.repository;

import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkOrderStatusChangeRepository extends JpaRepository<WorkOrderStatusChange, Long> {
}
