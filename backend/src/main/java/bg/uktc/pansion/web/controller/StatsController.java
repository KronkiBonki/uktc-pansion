package bg.uktc.pansion.web.controller;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.security.AppUserPrincipal;
import bg.uktc.pansion.service.StatsService;
import bg.uktc.pansion.service.StatsView;
import bg.uktc.pansion.service.support.StatsPeriods;
import bg.uktc.pansion.web.dto.response.StatsResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

/** Statistics over a day, week, month, school term or school year. */
@RestController
@RequestMapping("/api/v1/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COUNSELOR')")
    public StatsResponse stats(@AuthenticationPrincipal AppUserPrincipal principal,
                               @RequestParam(name = "period", required = false) String period,
                               @RequestParam(name = "dormitory", required = false) String dormitory) {
        StatsView v = statsService.stats(principal.getId(), StatsPeriods.parse(period), Dormitory.fromValue(dormitory));
        return new StatsResponse(
                v.period().name().toLowerCase(Locale.ROOT),
                v.granularity().name().toLowerCase(Locale.ROOT),
                v.dormitory() == null ? null : v.dormitory().getValue(),
                v.current().from(),
                v.current().to(),
                v.previous().from(),
                v.previous().to(),
                totals(v.totals()),
                totals(v.previousTotals()),
                v.buckets(),
                v.presence(),
                v.inspectionsPassed(),
                v.inspectionsFailed(),
                v.cleanupsGiven(),
                v.cleanupsDone(),
                v.kitchenByHour(),
                v.repairsByCategory().stream().map(c -> new StatsResponse.Count(c.key(), c.count())).toList(),
                v.cleanest().stream().map(StatsController::apartment).toList(),
                v.mostFailed().stream().map(StatsController::apartment).toList(),
                v.evacuations().stream()
                        .map(e -> new StatsResponse.Evacuation(e.startedAt(), e.drill(), e.seconds(), e.out(), e.total()))
                        .toList());
    }

    private static StatsResponse.Totals totals(StatsView.Totals t) {
        return new StatsResponse.Totals(t.presence(), t.inspectionsPassed(), t.inspectionsFailed(), t.cleanupsGiven(),
                t.cleanupsDone(), t.repairsCreated(), t.repairsFixed(), t.repairFixHours(), t.sosAlerts(),
                t.sosResponseSeconds(), t.guests(), t.kitchenRequests());
    }

    private static StatsResponse.Apartment apartment(StatsView.Apartment a) {
        return new StatsResponse.Apartment(a.dormitory(), a.unit(), a.passed(), a.failed());
    }
}
