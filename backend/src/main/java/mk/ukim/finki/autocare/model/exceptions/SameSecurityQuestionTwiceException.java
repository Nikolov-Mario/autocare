package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

public class SameSecurityQuestionTwiceException extends BadRequestException {

    public SameSecurityQuestionTwiceException() {
        super("SECURITY_QUESTIONS_SAME", "Изберете две различни прашања.", Map.of(), "question2Id");
    }
}
