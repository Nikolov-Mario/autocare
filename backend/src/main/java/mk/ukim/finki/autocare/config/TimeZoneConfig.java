package mk.ukim.finki.autocare.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;
import java.util.TimeZone;

/**
 * The shop works in one time zone (autocare.time-zone, Europe/Skopje).
 * <p>
 * Services ask the {@link Clock} for "now" and "today", so tests can fix the time.
 * The JVM default is set too, so that log times and any plain {@code LocalDate.now()} agree.
 * Moments ({@code Instant}) are stored and sent in UTC; the frontend shows them in this zone.
 */
@Configuration
public class TimeZoneConfig {

    private final ZoneId zone;

    public TimeZoneConfig(@Value("${autocare.time-zone}") String timeZone) {
        this.zone = ZoneId.of(timeZone);
        TimeZone.setDefault(TimeZone.getTimeZone(this.zone));
    }

    @Bean
    public Clock clock() {
        return Clock.system(this.zone);
    }
}
