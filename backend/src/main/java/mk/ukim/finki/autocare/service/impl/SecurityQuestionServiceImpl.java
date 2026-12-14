package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.SecurityQuestion;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.dto.MySecurityQuestionsResponse;
import mk.ukim.finki.autocare.model.dto.SecurityQuestionResponse;
import mk.ukim.finki.autocare.model.dto.SecurityQuestionsDto;
import mk.ukim.finki.autocare.model.exceptions.CurrentPasswordRequiredException;
import mk.ukim.finki.autocare.model.exceptions.SameSecurityQuestionTwiceException;
import mk.ukim.finki.autocare.model.exceptions.SecurityQuestionNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.UserNotFoundException;
import mk.ukim.finki.autocare.model.exceptions.WrongCurrentPasswordException;
import mk.ukim.finki.autocare.repository.SecurityQuestionRepository;
import mk.ukim.finki.autocare.repository.UserRepository;
import mk.ukim.finki.autocare.service.SecurityQuestionService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SecurityQuestionServiceImpl implements SecurityQuestionService {

    private final SecurityQuestionRepository securityQuestionRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public SecurityQuestionServiceImpl(SecurityQuestionRepository securityQuestionRepository,
                                       UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.securityQuestionRepository = securityQuestionRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public MySecurityQuestionsResponse findForUser(Long userId) {
        User user = getUser(userId);
        return new MySecurityQuestionsResponse(
                this.securityQuestionRepository.findAllByOrderByIdAsc().stream()
                        .map(SecurityQuestionResponse::from)
                        .toList(),
                user.getSecurityQuestion1() == null ? null : user.getSecurityQuestion1().getId(),
                user.getSecurityQuestion2() == null ? null : user.getSecurityQuestion2().getId());
    }

    @Override
    @Transactional
    public void choose(Long userId, SecurityQuestionsDto dto) {
        User user = getUser(userId);
        if (user.hasSecurityQuestions()) {
            checkCurrentPassword(user, dto.currentPassword());
        }
        if (dto.question1Id().equals(dto.question2Id())) {
            throw new SameSecurityQuestionTwiceException();
        }
        user.setSecurityQuestions(
                getQuestion(dto.question1Id()), SecurityAnswers.hash(this.passwordEncoder, dto.answer1()),
                getQuestion(dto.question2Id()), SecurityAnswers.hash(this.passwordEncoder, dto.answer2()));
    }

    private void checkCurrentPassword(User user, String currentPassword) {
        if (currentPassword == null || currentPassword.isEmpty()) {
            throw new CurrentPasswordRequiredException();
        }
        if (!this.passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new WrongCurrentPasswordException();
        }
    }

    private User getUser(Long id) {
        return this.userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    private SecurityQuestion getQuestion(Long id) {
        return this.securityQuestionRepository.findById(id).orElseThrow(() -> new SecurityQuestionNotFoundException(id));
    }
}
