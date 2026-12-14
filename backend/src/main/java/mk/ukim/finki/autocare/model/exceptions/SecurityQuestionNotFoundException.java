package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

public class SecurityQuestionNotFoundException extends NotFoundException {

    public SecurityQuestionNotFoundException(Long id) {
        super("SECURITY_QUESTION_NOT_FOUND", "Прашањето не е пронајдено.", Map.of("questionId", id));
    }
}
