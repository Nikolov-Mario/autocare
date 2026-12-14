package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

/** At least one answer is wrong; which one is not said. */
public class WrongSecurityAnswersException extends BadRequestException {

    public WrongSecurityAnswersException(int attemptsLeft) {
        super("SECURITY_ANSWERS_WRONG",
                attemptsLeft == 1
                        ? "Одговорите не се точни. Преостанува уште 1 обид."
                        : "Одговорите не се точни. Преостануваат уште %d обиди.".formatted(attemptsLeft),
                Map.of("attemptsLeft", attemptsLeft));
    }
}
