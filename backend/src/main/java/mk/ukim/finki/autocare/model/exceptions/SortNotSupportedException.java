package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

/** A list was asked to sort by a field it doesn't offer, for example {@code ?sort=notes} on the customers list. */
public class SortNotSupportedException extends BadRequestException {

    public SortNotSupportedException(String property) {
        super("SORT_NOT_SUPPORTED", "Листата не може да се подреди по ова поле.", Map.of("sort", property));
    }
}
