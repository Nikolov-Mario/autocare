package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.SecurityQuestion;

public record SecurityQuestionResponse(
        Long id,
        String text
) {

    public static SecurityQuestionResponse from(SecurityQuestion question) {
        return new SecurityQuestionResponse(question.getId(), question.getText());
    }
}
