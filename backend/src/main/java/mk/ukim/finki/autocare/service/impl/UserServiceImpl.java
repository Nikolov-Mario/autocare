package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.dto.CurrentUserResponse;
import mk.ukim.finki.autocare.model.dto.MechanicResponse;
import mk.ukim.finki.autocare.model.dto.NewMechanicDto;
import mk.ukim.finki.autocare.model.dto.NewPasswordDto;
import mk.ukim.finki.autocare.model.dto.PasswordChangeDto;
import mk.ukim.finki.autocare.model.dto.StaffResponse;
import mk.ukim.finki.autocare.model.dto.UserDto;
import mk.ukim.finki.autocare.model.dto.UserResponse;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.model.exceptions.AdminCannotBeDeactivatedException;
import mk.ukim.finki.autocare.model.exceptions.AdminPasswordResetNotAllowedException;
import mk.ukim.finki.autocare.model.exceptions.UserNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.UsernameAlreadyExistsException;
import mk.ukim.finki.autocare.model.exceptions.WrongCurrentPasswordException;
import mk.ukim.finki.autocare.model.validation.UsernameRules;
import mk.ukim.finki.autocare.repository.UserRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {

    /** ROLE_ADMIN sorts before ROLE_MECHANIC, so the admin is always first. */
    private static final Sort LIST_ORDER = Sort.by("role", "name", "id");

    private final UserRepository userRepository;
    private final WorkOrderRepository workOrderRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository, WorkOrderRepository workOrderRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.workOrderRepository = workOrderRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Used by the login. The username is matched ignoring case, as usernames are stored in lower case. */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        return this.userRepository.findByUsername(UsernameRules.normalize(username))
                .orElseThrow(() -> new UsernameNotFoundException(username));
    }

    @Override
    @Transactional(readOnly = true)
    public CurrentUserResponse findCurrent(Long id) {
        return CurrentUserResponse.from(getUser(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findSessionUser(Long id) {
        return this.userRepository.findById(id).filter(User::isActive);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> findAll(String search, Pageable pageable) {
        Pageable ordered = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), LIST_ORDER);
        String text = search == null ? "" : search.strip();
        Page<User> users = text.isEmpty()
                ? this.userRepository.findAll(ordered)
                : this.userRepository.findByNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(text, text, ordered);
        return users.map(UserResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MechanicResponse> findAssignable() {
        return this.userRepository.findByActiveTrue(LIST_ORDER).stream().map(MechanicResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffResponse> findStaff() {
        Sort activeFirst = Sort.by(Sort.Direction.DESC, "active").and(LIST_ORDER);
        return this.userRepository.findAll(activeFirst).stream().map(StaffResponse::from).toList();
    }

    @Override
    @Transactional
    public UserResponse addMechanic(NewMechanicDto dto) {
        String username = UsernameRules.normalize(dto.username());
        if (this.userRepository.existsByUsername(username)) {
            throw new UsernameAlreadyExistsException(username);
        }
        User mechanic = new User(username, this.passwordEncoder.encode(dto.password()), normalizeName(dto.name()),
                Role.ROLE_MECHANIC);
        return UserResponse.from(this.userRepository.save(mechanic));
    }

    @Override
    @Transactional
    public UserResponse edit(Long id, UserDto dto) {
        User user = getUser(id);
        String username = UsernameRules.normalize(dto.username());
        if (this.userRepository.existsByUsernameAndIdNot(username, id)) {
            throw new UsernameAlreadyExistsException(username);
        }
        user.setUsername(username);
        user.setName(normalizeName(dto.name()));
        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public void resetPassword(Long id, NewPasswordDto dto) {
        User user = getUser(id);
        if (user.isAdmin()) {
            throw new AdminPasswordResetNotAllowedException();
        }
        user.setPassword(this.passwordEncoder.encode(dto.newPassword()));
    }

    /**
     * The user is locked first, so nobody can give them another work order or booking in the meantime. A job that was
     * completed before and is reopened keeps their name, because they did the work.
     */
    @Override
    @Transactional
    public UserResponse deactivate(Long id) {
        User user = this.userRepository.findByIdForUpdate(id).orElseThrow(() -> new UserNotFoundException(id));
        if (user.isAdmin()) {
            throw new AdminCannotBeDeactivatedException();
        }
        user.setActive(false);
        this.workOrderRepository.findNeverCompletedForUpdate(user, WorkOrderStatus.UNFINISHED)
                .forEach(workOrder -> workOrder.setMechanic(null));
        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public UserResponse reactivate(Long id) {
        User user = getUser(id);
        user.setActive(true);
        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public void changeOwnPassword(Long userId, PasswordChangeDto dto) {
        User user = getUser(userId);
        if (!this.passwordEncoder.matches(dto.currentPassword(), user.getPassword())) {
            throw new WrongCurrentPasswordException();
        }
        user.setPassword(this.passwordEncoder.encode(dto.newPassword()));
    }

    private User getUser(Long id) {
        return this.userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    /** "  Марко   Петровски " → "Марко Петровски" */
    private static String normalizeName(String name) {
        return name.strip().replaceAll("\\s+", " ");
    }
}
