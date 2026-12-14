package mk.ukim.finki.autocare.model.dto;

import java.util.List;

/**
 * What the security-questions form needs: the preset list to pick from, and the admin's current two picks
 * (empty before the first setup). The answers are never sent back.
 */
public record MySecurityQuestionsResponse(
        List<SecurityQuestionResponse> questions,
        Long question1Id,
        Long question2Id
) {
}
