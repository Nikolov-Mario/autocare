package mk.ukim.finki.autocare.web.rest;

import jakarta.validation.Valid;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.dto.MySecurityQuestionsResponse;
import mk.ukim.finki.autocare.model.dto.PasswordChangeDto;
import mk.ukim.finki.autocare.model.dto.SecurityQuestionsDto;
import mk.ukim.finki.autocare.service.SecurityQuestionService;
import mk.ukim.finki.autocare.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** My profile: every user changes their own password; the admin also manages the recovery questions. */
@RestController
@RequestMapping("/api/profile")
public class ProfileRestController {

    private final UserService userService;
    private final SecurityQuestionService securityQuestionService;

    public ProfileRestController(UserService userService, SecurityQuestionService securityQuestionService) {
        this.userService = userService;
        this.securityQuestionService = securityQuestionService;
    }

    @PostMapping("/password")
    public void changePassword(@AuthenticationPrincipal User user, @Valid @RequestBody PasswordChangeDto dto) {
        this.userService.changeOwnPassword(user.getId(), dto);
    }

    /** The preset list and the admin's current picks, for the forced setup and for My profile. */
    @GetMapping("/security-questions")
    @PreAuthorize("hasRole('ADMIN')")
    public MySecurityQuestionsResponse securityQuestions(@AuthenticationPrincipal User user) {
        return this.securityQuestionService.findForUser(user.getId());
    }

    @PostMapping("/security-questions")
    @PreAuthorize("hasRole('ADMIN')")
    public void chooseSecurityQuestions(@AuthenticationPrincipal User user,
                                        @Valid @RequestBody SecurityQuestionsDto dto) {
        this.securityQuestionService.choose(user.getId(), dto);
    }
}
