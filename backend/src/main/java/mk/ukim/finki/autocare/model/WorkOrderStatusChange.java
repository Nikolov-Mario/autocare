package mk.ukim.finki.autocare.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

import java.time.Instant;

/**
 * One line of a work order's status log: from which status to which, who changed it and when. The first line is
 * written when the work order is created and has no "from".
 * <p>
 * A line is written once and never edited, so it has no setters. It is also the one entity that doesn't extend
 * {@link BaseEntity}: its own "changed by" and "changed at" already say what the audit fields would.
 */
@Getter
@NoArgsConstructor
@Entity
@Table(name = "work_order_status_changes")
public class WorkOrderStatusChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    /** Empty on the first line only. */
    @Enumerated(EnumType.STRING)
    private WorkOrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkOrderStatus toStatus;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by", nullable = false)
    private User changedBy;

    @Column(nullable = false)
    private Instant changedAt;

    public WorkOrderStatusChange(WorkOrder workOrder, WorkOrderStatus fromStatus, WorkOrderStatus toStatus,
                                 User changedBy, Instant changedAt) {
        this.workOrder = workOrder;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }
}
