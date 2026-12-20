package mk.ukim.finki.autocare.repository;

import jakarta.persistence.LockModeType;
import mk.ukim.finki.autocare.model.WorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {

    /**
     * The work order, locked until the transaction ends. Anyone else who wants to change it waits here and then
     * reads it as it has become, so two changes at the same moment are made one after the other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WorkOrder w where w.id = :id")
    Optional<WorkOrder> findByIdForUpdate(Long id);
}
