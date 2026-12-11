package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.dto.UserResponse;
import mk.ukim.finki.autocare.model.exceptions.UserNotFoundException;
import mk.ukim.finki.autocare.repository.UserRepository;
import mk.ukim.finki.autocare.service.UserService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        return this.userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(username));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return this.userRepository.findById(id)
                .map(UserResponse::from)
                .orElseThrow(() -> new UserNotFoundException(id));
    }
}
