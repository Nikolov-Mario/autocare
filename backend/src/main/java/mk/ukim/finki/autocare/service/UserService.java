package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.dto.CurrentUserResponse;
import mk.ukim.finki.autocare.model.dto.MechanicResponse;
import mk.ukim.finki.autocare.model.dto.NewMechanicDto;
import mk.ukim.finki.autocare.model.dto.NewPasswordDto;
import mk.ukim.finki.autocare.model.dto.PasswordChangeDto;
import mk.ukim.finki.autocare.model.dto.StaffResponse;
import mk.ukim.finki.autocare.model.dto.UserDto;
import mk.ukim.finki.autocare.model.dto.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.List;
import java.util.Optional;

public interface UserService extends UserDetailsService {

    /** The logged-in user, read fresh, with whether the admin still has to set the security questions. */
    CurrentUserResponse findCurrent(Long id);

    /**
     * The user behind a login session, read fresh from the database.
     * Empty when the account no longer exists or has been deactivated, which ends the session.
     */
    Optional<User> findSessionUser(Long id);

    /** The users list: the admin first, then by name; {@code search} matches part of the name or username. */
    Page<UserResponse> findAll(String search, Pageable pageable);

    /** Who a work order can be assigned to: the active mechanics and the admin, in the same order. Not paginated. */
    List<MechanicResponse> findAssignable();

    /**
     * Everyone with an account, for finding the work they did: the admin first, then the active mechanics by name, then
     * the deactivated ones. Not paginated.
     */
    List<StaffResponse> findStaff();

    UserResponse addMechanic(NewMechanicDto dto);

    UserResponse edit(Long id, UserDto dto);

    /** Sets a new password for a mechanic. The admin's own password is changed in My profile instead. */
    void resetPassword(Long id, NewPasswordDto dto);

    /**
     * The user can't log in any more, and an open session ends at its next request. Never the admin.
     * <p>
     * Their unfinished work orders become unassigned, open bookings included; completed ones keep their name, and so
     * does one that was completed before and is reopened now.
     */
    UserResponse deactivate(Long id);

    UserResponse reactivate(Long id);

    /** A user changes their own password, after giving the current one. */
    void changeOwnPassword(Long userId, PasswordChangeDto dto);
}
