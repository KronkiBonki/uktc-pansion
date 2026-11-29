package bg.uktc.pansion.service.support;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.regex.Pattern;

/** Limits for guest visits. */
@Component
public class VisitRules {

    public static final int MAX_DAYS_AHEAD = 14;
    public static final int MAX_OPEN_PER_STUDENT = 3;
    private static final Pattern TIME = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");

    /** A visit can be asked for today up to two weeks ahead. */
    public boolean dateAllowed(LocalDate date, LocalDate today) {
        return date != null && !date.isBefore(today) && !date.isAfter(today.plusDays(MAX_DAYS_AHEAD));
    }

    /** Optional "HH:mm". */
    public boolean timeValid(String time) {
        return time == null || time.isBlank() || TIME.matcher(time.trim()).matches();
    }
}
