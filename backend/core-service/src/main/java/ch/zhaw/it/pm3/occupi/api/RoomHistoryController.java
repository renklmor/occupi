package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.history.api.HistoryAPI;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api", "/api/v1"})
public class RoomHistoryController {

    private static final int DEFAULT_DAYS = 7;
    private static final int MAX_DAYS = 31;
    private static final int HOURS_PER_DAY = 24;

    private final BuildingController buildingController;
    private final Clock clock;

    @Autowired
    public RoomHistoryController(BuildingController buildingController) {
        this(buildingController, Clock.systemDefaultZone());
    }

    RoomHistoryController(BuildingController buildingController, Clock clock) {
        this.buildingController = buildingController;
        this.clock = clock;
    }

    @GetMapping("/rooms/{roomName}/history")
    public ResponseEntity<List<HistoryEntryDTO>> getRoomHistory(@PathVariable String roomName) {
        Map<LocalDateTime, Integer> history = buildingController.getHistoryAPI().getRoomUsageHistory(roomName);
        List<HistoryEntryDTO> entries = history.entrySet().stream()
                .map(e -> new HistoryEntryDTO(e.getKey(), e.getValue()))
                .toList();
        return ResponseEntity.ok(entries);
    }

    /**
     * Returns daily-aggregated occupancy for the last {@code days} days (default 7, capped at 31).
     * Each entry covers a full calendar day and reports average + peak occupancy and the sample count.
     */
    @GetMapping("/rooms/{roomName}/history/daily")
    public ResponseEntity<List<DailyBucketDTO>> getDailyHistory(
            @PathVariable String roomName,
            @RequestParam(name = "days", required = false) Integer days
    ) {
        int requestedDays = clampDays(days);
        LocalDate today = LocalDate.now(clock);
        LocalDate windowStart = today.minusDays(requestedDays - 1L);
        LocalDateTime from = windowStart.atStartOfDay();
        LocalDateTime to = today.plusDays(1).atStartOfDay();

        HistoryAPI historyAPI = buildingController.getHistoryAPI();
        Map<LocalDateTime, Integer> history = historyAPI.getRoomUsageHistoryBetween(roomName, from, to);

        List<DailyBucketDTO> buckets = new ArrayList<>(requestedDays);
        for (int offset = 0; offset < requestedDays; offset++) {
            LocalDate day = windowStart.plusDays(offset);
            Aggregate aggregate = aggregateForDay(history, day);
            buckets.add(new DailyBucketDTO(day.toString(),
                    aggregate.average(),
                    aggregate.peak(),
                    aggregate.count()));
        }
        return ResponseEntity.ok(buckets);
    }

    /**
     * Returns 24 hourly buckets (0..23) for the given calendar day. Each bucket reports the
     * average + peak occupancy seen during that hour, or zero/empty stats if there were no readings.
     */
    @GetMapping("/rooms/{roomName}/history/hourly")
    public ResponseEntity<List<HourlyBucketDTO>> getHourlyHistory(
            @PathVariable String roomName,
            @RequestParam(name = "date", required = false) String dateParam
    ) {
        LocalDate day = parseDateOrToday(dateParam);
        LocalDateTime from = day.atStartOfDay();
        LocalDateTime to = day.plusDays(1).atStartOfDay();

        HistoryAPI historyAPI = buildingController.getHistoryAPI();
        Map<LocalDateTime, Integer> history = historyAPI.getRoomUsageHistoryBetween(roomName, from, to);

        List<HourlyBucketDTO> buckets = new ArrayList<>(HOURS_PER_DAY);
        for (int hour = 0; hour < HOURS_PER_DAY; hour++) {
            Aggregate aggregate = aggregateForHour(history, hour);
            buckets.add(new HourlyBucketDTO(hour, aggregate.average(), aggregate.peak(), aggregate.count()));
        }
        return ResponseEntity.ok(buckets);
    }

    private int clampDays(Integer requested) {
        if (requested == null || requested <= 0) {
            return DEFAULT_DAYS;
        }
        return Math.min(requested, MAX_DAYS);
    }

    private LocalDate parseDateOrToday(String dateParam) {
        if (dateParam == null || dateParam.isBlank()) {
            return LocalDate.now(clock);
        }
        try {
            return LocalDate.parse(dateParam);
        } catch (DateTimeParseException e) {
            throw new InvalidDateParameterException("Invalid date parameter: " + dateParam);
        }
    }

    private Aggregate aggregateForDay(Map<LocalDateTime, Integer> history, LocalDate day) {
        return aggregate(history, (timestamp) -> timestamp.toLocalDate().equals(day));
    }

    private Aggregate aggregateForHour(Map<LocalDateTime, Integer> history, int hour) {
        return aggregate(history, (timestamp) -> timestamp.getHour() == hour);
    }

    private Aggregate aggregate(Map<LocalDateTime, Integer> history,
                                java.util.function.Predicate<LocalDateTime> filter) {
        long total = 0L;
        int peak = 0;
        int count = 0;
        for (Map.Entry<LocalDateTime, Integer> entry : history.entrySet()) {
            if (!filter.test(entry.getKey())) {
                continue;
            }
            int value = entry.getValue();
            total += value;
            count++;
            if (value > peak) {
                peak = value;
            }
        }
        int average = count == 0 ? 0 : (int) Math.round((double) total / count);
        return new Aggregate(average, peak, count);
    }

    record HistoryEntryDTO(LocalDateTime timestamp, int occupancy) {}

    record DailyBucketDTO(String date, int averageOccupancy, int peakOccupancy, int sampleCount) {}

    record HourlyBucketDTO(int hour, int averageOccupancy, int peakOccupancy, int sampleCount) {}

    private record Aggregate(int average, int peak, int count) {}
}
