package mk.ukim.finki.autocare.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * One part used on a work order: a free-text name and a quantity, for example "Масло 5W-30 (литри)" × 4.5.
 * There is no parts catalog, stock or price, and a unit that matters is written in the name.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "part_lines")
public class PartLine extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    @Column(nullable = false, length = 100)
    private String name;

    /** Greater than 0, with up to 2 decimal places; the column holds at most 9999.99. */
    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal quantity;

    public PartLine(WorkOrder workOrder, String name, BigDecimal quantity) {
        this.workOrder = workOrder;
        this.name = name;
        this.quantity = quantity;
    }
}
