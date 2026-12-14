package mk.ukim.finki.autocare.web.rest;

/**
 * Macedonian messages for the general errors, shared by the global error handler and the security handlers.
 * Messages for specific cases live in their exception classes.
 */
public final class ErrorMessages {

    public static final String VALIDATION_FAILED = "Проверете ги означените полиња.";
    public static final String INVALID_REQUEST = "Барањето не е во очекуваниот облик.";
    public static final String NOT_FOUND = "Бараната адреса не постои.";
    public static final String INTERNAL_ERROR = "Настана неочекувана грешка. Обидете се повторно.";

    public static final String UNAUTHORIZED = "Не сте најавени. Најавете се повторно.";
    public static final String BAD_CREDENTIALS = "Погрешно корисничко име или лозинка.";
    public static final String USER_DEACTIVATED = "Оваа корисничка сметка е деактивирана. Обратете се кај администраторот.";
    public static final String FORBIDDEN = "Немате пристап до ова.";
    public static final String CSRF_TOKEN_INVALID = "Страницата е застарена. Освежете ја и обидете се повторно.";
    public static final String SECURITY_QUESTIONS_REQUIRED =
            "Пред да продолжите, изберете ги безбедносните прашања за обновување на лозинката.";

    private ErrorMessages() {
    }
}
