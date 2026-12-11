package mk.ukim.finki.autocare.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mk.ukim.finki.autocare.model.enumerations.Role;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * A staff member who logs in: the admin or a mechanic. Customers never log in.
 * <p>
 * Users are never deleted, only deactivated. A deactivated user fails {@link #isEnabled()},
 * so they can't log in.
 * The id is a number rather than the username, because the admin can change usernames.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "app_users")
public class User extends BaseEntity implements UserDetails {

    @Column(nullable = false, unique = true)
    private String username;

    /** BCrypt hash, never the password itself. */
    @Column(nullable = false)
    private String password;

    /** Full name, shown in the header and on work orders, for example "Марко Петровски". */
    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private boolean active = true;

    public User(String username, String password, String name, Role role) {
        this.username = username;
        this.password = password;
        this.name = name;
        this.role = role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(this.role);
    }

    @Override
    public boolean isEnabled() {
        return this.active;
    }
}
