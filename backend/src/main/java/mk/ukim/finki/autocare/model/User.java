package mk.ukim.finki.autocare.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mk.ukim.finki.autocare.model.enumerations.Role;
import org.hibernate.annotations.ColumnDefault;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * A staff member who logs in: the admin or a mechanic. Customers never log in.
 * <p>
 * Users are never deleted, only deactivated. A deactivated user fails {@link #isEnabled()},
 * so they can't log in.
 * The id is a number rather than the username, because the admin can change usernames.
 * <p>
 * Only the admin uses the recovery fields: two questions from the preset list with their hashed answers,
 * and the count of wrong recovery attempts with the time recovery stays locked until.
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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "security_question_1_id")
    private SecurityQuestion securityQuestion1;

    /** Hash of the normalised answer, never the answer itself. */
    private String securityAnswer1Hash;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "security_question_2_id")
    private SecurityQuestion securityQuestion2;

    private String securityAnswer2Hash;

    /** Wrong recovery attempts since the last success or lock. */
    @ColumnDefault("0")
    @Column(nullable = false)
    private int failedRecoveryAttempts;

    /** Recovery is refused until this moment; empty when not locked. */
    private Instant recoveryLockedUntil;

    public User(String username, String password, String name, Role role) {
        this.username = username;
        this.password = password;
        this.name = name;
        this.role = role;
    }

    /** True once both recovery questions are chosen. The admin can't use the app until then. */
    public boolean hasSecurityQuestions() {
        return this.securityQuestion1 != null && this.securityQuestion2 != null;
    }

    public void setSecurityQuestions(SecurityQuestion question1, String answer1Hash,
                                     SecurityQuestion question2, String answer2Hash) {
        this.securityQuestion1 = question1;
        this.securityAnswer1Hash = answer1Hash;
        this.securityQuestion2 = question2;
        this.securityAnswer2Hash = answer2Hash;
    }

    public void clearSecurityQuestions() {
        setSecurityQuestions(null, null, null, null);
    }

    public void clearRecoveryLock() {
        this.failedRecoveryAttempts = 0;
        this.recoveryLockedUntil = null;
    }

    public boolean isRecoveryLockedAt(Instant now) {
        return this.recoveryLockedUntil != null && now.isBefore(this.recoveryLockedUntil);
    }

    public boolean isAdmin() {
        return this.role == Role.ROLE_ADMIN;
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
