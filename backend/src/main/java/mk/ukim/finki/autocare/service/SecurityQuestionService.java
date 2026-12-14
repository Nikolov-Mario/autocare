package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.MySecurityQuestionsResponse;
import mk.ukim.finki.autocare.model.dto.SecurityQuestionsDto;

/** The admin's two recovery questions: picked from the preset list, with hashed answers. */
public interface SecurityQuestionService {

    /** The preset list, plus the user's current picks. */
    MySecurityQuestionsResponse findForUser(Long userId);

    /**
     * Sets the user's two questions and answers. The questions must differ. When the user already has
     * questions, the current password is checked first; the forced first setup doesn't ask for it.
     */
    void choose(Long userId, SecurityQuestionsDto dto);
}
