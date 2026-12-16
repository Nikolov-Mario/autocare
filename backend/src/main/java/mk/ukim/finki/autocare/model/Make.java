package mk.ukim.finki.autocare.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A car manufacturer from the catalog, for example "Volkswagen". Every vehicle has one.
 * <p>
 * The admin can add and rename makes. A make that a vehicle uses can't be deleted.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "makes", uniqueConstraints = @UniqueConstraint(name = "uk_makes_name", columnNames = "name"))
public class Make extends BaseEntity {

    @Column(nullable = false)
    private String name;

    public Make(String name) {
        this.name = name;
    }
}
