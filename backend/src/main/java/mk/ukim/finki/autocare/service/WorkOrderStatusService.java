package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.dto.StatusChangeDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderStatusResponse;

/** The one place that moves work orders between statuses and writes their status log. */
public interface WorkOrderStatusService {

    /**
     * Moves a work order to another status and adds a line to its status log. Refused when the user may not make
     * the move, when the work order no longer has the status the user's screen was showing, and when the move isn't
     * possible. A refused move changes nothing.
     *
     * @param userId the logged-in user who makes the move
     */
    WorkOrderStatusResponse changeStatus(Long id, Long userId, StatusChangeDto dto);

    /**
     * Writes the first line of a new work order's status log, with no "from". Call it once, right after saving the
     * new work order, in the same transaction.
     */
    void startLog(WorkOrder workOrder, User createdBy);
}
