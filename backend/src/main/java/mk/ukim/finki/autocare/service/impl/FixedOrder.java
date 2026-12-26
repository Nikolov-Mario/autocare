package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.exceptions.SortNotSupportedException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** For the lists that always come in the same order. */
final class FixedOrder {

    private FixedOrder() {
    }

    /** The requested page in the list's own order; a request for any order is refused. */
    static Pageable page(Pageable requested, Sort order) {
        requested.getSort().stream().findFirst().ifPresent(other -> {
            throw new SortNotSupportedException(other.getProperty());
        });
        return PageRequest.of(requested.getPageNumber(), requested.getPageSize(), order);
    }
}
