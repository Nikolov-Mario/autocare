package mk.ukim.finki.autocare.model.exceptions;

/** A work order can't be completed until "work done" is filled in. Shown under that field. */
public class WorkDoneRequiredException extends ConflictException {

    public WorkDoneRequiredException() {
        super("WORK_DONE_REQUIRED", "Внесете ја извршената работа пред да го завршите налогот.", null, "workDone");
    }
}
