package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.exceptions.SortNotSupportedException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** For the lists the user can sort. {@link FixedOrder} is for the others. */
final class ChosenOrder {

    private ChosenOrder() {
    }

    /**
     * The requested page in the requested order, followed by the list's default order, so records that are the same in
     * the chosen field always come in the same order too.
     *
     * @param fields       the fields the list can be sorted by, and the properties each one sorts on; a request for any
     *                     other field is refused
     * @param defaultOrder the list's own order, used alone when the request asks for none
     */
    static Pageable page(Pageable requested, Map<String, List<String>> fields, Sort defaultOrder) {
        List<Sort.Order> orders = new ArrayList<>();
        for (Sort.Order order : requested.getSort()) {
            List<String> properties = fields.get(order.getProperty());
            if (properties == null) {
                throw new SortNotSupportedException(order.getProperty());
            }
            properties.forEach(property -> orders.add(new Sort.Order(order.getDirection(), property)));
        }
        for (Sort.Order order : defaultOrder) {
            if (orders.stream().noneMatch(chosen -> chosen.getProperty().equals(order.getProperty()))) {
                orders.add(order);
            }
        }
        return PageRequest.of(requested.getPageNumber(), requested.getPageSize(), Sort.by(orders));
    }
}
