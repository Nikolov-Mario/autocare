package mk.ukim.finki.autocare.repository;

import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.WorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface PartLineRepository extends JpaRepository<PartLine, Long> {

    /** The parts used on a work order, in the order they were entered. */
    List<PartLine> findByWorkOrderOrderById(WorkOrder workOrder);

    /** The parts used on all of these work orders together, in the order they were entered. */
    List<PartLine> findByWorkOrderInOrderById(Collection<WorkOrder> workOrders);
}
