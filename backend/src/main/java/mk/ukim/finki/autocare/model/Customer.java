package mk.ukim.finki.autocare.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A private individual whose vehicles the shop services. A record only: customers never log in.
 * A company's cars are filed under a contact person.
 * <p>
 * The phone is stored normalised, for example "+38970123456", and no two customers share it,
 * deactivated ones included. A customer that is in use is deactivated rather than deleted:
 * hidden from lists and pickers, with the history kept.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "customers", uniqueConstraints = @UniqueConstraint(name = "uk_customers_phone", columnNames = "phone"))
public class Customer extends BaseEntity {

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    /** Normalised: a local number becomes +389…, a foreign one keeps its leading "+". */
    @Column(nullable = false)
    private String phone;

    private String email;

    private String address;

    @Column(length = 2000)
    private String notes;

    @Column(nullable = false)
    private boolean active = true;

    public Customer(String firstName, String lastName, String phone) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
    }
}
