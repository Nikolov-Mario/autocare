package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

/** A vehicle's year is from 1950 to next year, counted in the shop's time zone. Shown under the year field. */
public class YearOutOfRangeException extends BadRequestException {

    public YearOutOfRangeException(int min, int max) {
        super("YEAR_OUT_OF_RANGE", "Годината мора да биде од %d до %d.".formatted(min, max),
                Map.of("min", min, "max", max), "year");
    }
}
