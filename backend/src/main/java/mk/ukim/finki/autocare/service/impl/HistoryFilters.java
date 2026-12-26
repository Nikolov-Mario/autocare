package mk.ukim.finki.autocare.service.impl;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.model.validation.PlateRules;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The conditions the global history is filtered by, one method for each. They are put together in Java rather than
 * written as one query, because there's one condition for every word the admin types.
 */
final class HistoryFilters {

    private HistoryFilters() {
    }

    /** Only the completed ones are history. */
    static Specification<WorkOrder> completed() {
        return (workOrder, query, builder) -> builder.equal(workOrder.get("status"), WorkOrderStatus.COMPLETED);
    }

    static Specification<WorkOrder> completedFrom(Instant from) {
        return (workOrder, query, builder) -> builder.greaterThanOrEqualTo(workOrder.get("completedAt"), from);
    }

    static Specification<WorkOrder> completedBefore(Instant until) {
        return (workOrder, query, builder) -> builder.lessThan(workOrder.get("completedAt"), until);
    }

    static Specification<WorkOrder> doneBy(Long mechanicId) {
        return (workOrder, query, builder) -> builder.equal(workOrder.get("mechanic").get("id"), mechanicId);
    }

    static Specification<WorkOrder> ofMake(Long makeId) {
        return (workOrder, query, builder) ->
                builder.equal(workOrder.get("vehicle").get("make").get("id"), makeId);
    }

    /**
     * The word is somewhere in the plate, the reason, the work done or the name of a part, ignoring upper/lower case.
     * In the plate, spaces and dashes don't count.
     */
    static Specification<WorkOrder> mentions(String word) {
        String text = LikePatterns.contains(word.toLowerCase(Locale.ROOT));
        String plateKey = PlateRules.searchKey(word);
        return (workOrder, query, builder) -> {
            List<Predicate> places = new ArrayList<>();
            places.add(like(builder, workOrder, "reason", text));
            places.add(like(builder, workOrder, "workDone", text));
            places.add(hasPart(workOrder, query, builder, text));
            // A word that is only a dash has nothing to look for in a plate. An empty pattern would match every one.
            if (!plateKey.isEmpty()) {
                places.add(builder.like(workOrder.get("vehicle").get("plateKey"), LikePatterns.contains(plateKey),
                        LikePatterns.ESCAPE));
            }
            return builder.or(places.toArray(Predicate[]::new));
        };
    }

    /** One of its parts has the text in its name. Several of them still give the work order once. */
    private static Predicate hasPart(Root<WorkOrder> workOrder, CriteriaQuery<?> query, CriteriaBuilder builder,
                                     String text) {
        Subquery<Long> parts = query.subquery(Long.class);
        Root<PartLine> part = parts.from(PartLine.class);
        parts.select(part.get("id"))
                .where(builder.equal(part.get("workOrder"), workOrder), like(builder, part, "name", text));
        return builder.exists(parts);
    }

    /** @param pattern in lower case */
    private static Predicate like(CriteriaBuilder builder, Root<?> record, String field, String pattern) {
        return builder.like(builder.lower(record.get(field)), pattern, LikePatterns.ESCAPE);
    }
}
