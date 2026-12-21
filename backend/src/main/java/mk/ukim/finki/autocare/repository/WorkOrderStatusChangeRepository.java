package mk.ukim.finki.autocare.repository;

import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkOrderStatusChangeRepository extends JpaRepository<WorkOrderStatusChange, Long> {

    /** A work order's status log, oldest line first, each with the user who changed it. */
    @EntityGraph(attributePaths = "changedBy")
    List<WorkOrderStatusChange> findByWorkOrderOrderByChangedAtAscIdAsc(WorkOrder workOrder);
}
