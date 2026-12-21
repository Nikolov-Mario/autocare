package mk.ukim.finki.autocare.bootstrap;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Turns the demo work orders' "2 days ago at 09:10" into moments, counted back from when the backend starts, so the
 * boards always have cars that came in today and jobs completed today.
 * <p>
 * Days are the shop's working days: Sundays are skipped. The order of two moments never depends on the day or the
 * hour the backend starts at. If it starts early in the morning, everything that happened "today" is moved earlier
 * by the same amount, so nothing is in the future.
 */
final class DemoTimeline {

    /** The latest time of day the demo work orders use for today. */
    static final LocalTime LATEST_TODAY = LocalTime.of(9, 10);

    private final Clock clock;
    private final LocalDate today;
    private final Instant startOfToday;

    /** How much earlier today's moments are, zero unless the backend starts before {@link #LATEST_TODAY}. */
    private final Duration earlier;

    DemoTimeline(Clock clock) {
        this.clock = clock;
        this.today = LocalDate.now(clock);
        this.startOfToday = this.today.atStartOfDay(clock.getZone()).toInstant();
        Duration untilLatest = Duration.between(Instant.now(clock), at(this.today, LATEST_TODAY));
        this.earlier = untilLatest.isPositive() ? untilLatest : Duration.ZERO;
    }

    /** The given time, that many working days ago; 0 is today, also on a Sunday. */
    Instant at(int workingDaysAgo, LocalTime time) {
        if (workingDaysAgo > 0) {
            return at(workingDay(workingDaysAgo), time);
        }
        Instant moment = at(this.today, time).minus(this.earlier);
        return moment.isBefore(this.startOfToday) ? this.startOfToday : moment;
    }

    private Instant at(LocalDate day, LocalTime time) {
        return day.atTime(time).atZone(this.clock.getZone()).toInstant();
    }

    private LocalDate workingDay(int daysAgo) {
        LocalDate day = this.today;
        int left = daysAgo;
        while (left > 0) {
            day = day.minusDays(1);
            if (day.getDayOfWeek() != DayOfWeek.SUNDAY) {
                left--;
            }
        }
        return day;
    }
}
