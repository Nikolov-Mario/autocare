package mk.ukim.finki.autocare.model.dto;

/** The admin's two recovery questions, as text. */
public record RecoveryQuestionsResponse(
        String question1,
        String question2
) {
}
