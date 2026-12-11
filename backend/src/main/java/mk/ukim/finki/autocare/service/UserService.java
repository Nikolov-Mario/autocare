package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.UserResponse;
import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService {

    UserResponse findById(Long id);
}
