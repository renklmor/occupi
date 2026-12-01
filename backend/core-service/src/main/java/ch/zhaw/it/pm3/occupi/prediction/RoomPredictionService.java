package ch.zhaw.it.pm3.occupi.prediction;

import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.history.api.HistoryAPI;
import ch.zhaw.it.pm3.occupi.model.Building;
import ch.zhaw.it.pm3.occupi.model.Room;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.TreeSet;

/**
 * Produces short-horizon room occupancy predictions from historical measurements.
 */
@Service
public class RoomPredictionService {

    static final int PREDICTION_LIMIT = 3;
    static final int HOURS_PER_DAY = 24;
    static final int DAILY_RANGE_DAYS = 7;
    private static final String METHOD = "historical_average";

    private final BuildingController buildingController;
    private final HistoryAPI historyAPI;
    private final Clock clock;

    /**
     * Creates the prediction service used by the running application.
     *
     * @param buildingController controller used to resolve buildings and rooms
     * @param historyAPI         history API providing measured occupancy data
     */
    @Autowired
    public RoomPredictionService(BuildingController buildingController, HistoryAPI historyAPI) {
        this(buildingController, historyAPI, Clock.systemDefaultZone());
    }

    /**
     * Creates a prediction service with a custom clock (used in tests to control time).
     *
     * @param buildingController controller used to resolve buildings and rooms
     * @param historyAPI         history API providing measured occupancy data
     * @param clock              clock used to determine the current time
     */
    RoomPredictionService(BuildingController buildingController, HistoryAPI historyAPI, Clock clock) {
        this.buildingController = Objects.requireNonNull(buildingController);
        this.historyAPI = Objects.requireNonNull(historyAPI);
        this.clock = Objects.requireNonNull(clock);
    }

    /**
     * Builds the prediction response for a room in a building using the legacy three-slot behaviour.
     *
     * @param buildingName building full name
     * @param roomName     room name
     * @return prediction response payload
     */
    public RoomPredictionResponse getRoomPrediction(String buildingName, String roomName) {
        return getRoomPrediction(buildingName, roomName, PredictionRange.LEGACY);
    }

    /**
     * Builds the prediction response for a room in a building.
     *
     * @param buildingName building full name
     * @param roomName     room name
     * @param range        bucket granularity and horizon for the response
     * @return prediction response payload
     */
    public RoomPredictionResponse getRoomPrediction(String buildingName, String roomName, PredictionRange range) {
        Building building = buildingController.getBuildingByName(buildingName)
                .orElseThrow(() -> new PredictionTargetNotFoundException("Building not found: " + buildingName));
        Room room = findRoom(building, roomName)
                .orElseThrow(() -> new PredictionTargetNotFoundException("Room not found: " + roomName));

        Map<LocalDateTime, Integer> history = historyAPI.getRoomUsageHistory(room.getName());
        LocalDateTime now = LocalDateTime.now(clock);

        if (history.isEmpty()) {
            return new RoomPredictionResponse(
                    building.buildingInfo().fullName(),
                    room.getName(),
                    room.getSeats(),
                    METHOD,
                    now,
                    false,
                    List.of()
            );
        }

        List<PredictionSlot> predictions = switch (range) {
            case HOURLY -> hourlyPredictionsForTomorrow(room, history, now);
            case DAILY -> dailyPredictionsForNextWeek(room, history, now);
            case LEGACY -> nextPredictionSlots(history, now, PREDICTION_LIMIT).stream()
                    .map(slotStart -> predictSlot(room, history, slotStart))
                    .toList();
        };

        return new RoomPredictionResponse(
                building.buildingInfo().fullName(),
                room.getName(),
                room.getSeats(),
                METHOD,
                now,
                true,
                predictions
        );
    }

    /**
     * Generates 24 hourly prediction slots for tomorrow (00:00, 01:00, ..., 23:00).
     */
    List<PredictionSlot> hourlyPredictionsForTomorrow(Room room, Map<LocalDateTime, Integer> history, LocalDateTime now) {
        LocalDate tomorrow = now.toLocalDate().plusDays(1);
        List<PredictionSlot> slots = new ArrayList<>(HOURS_PER_DAY);
        for (int hour = 0; hour < HOURS_PER_DAY; hour++) {
            LocalDateTime slotStart = LocalDateTime.of(tomorrow, LocalTime.of(hour, 0));
            slots.add(predictSlot(room, history, slotStart));
        }
        return slots;
    }

    /**
     * Generates 7 daily prediction slots starting tomorrow. The predicted occupancy for each day is
     * the mean of the 24 hourly predictions for that day, so it represents the expected average
     * load on that calendar day.
     */
    List<PredictionSlot> dailyPredictionsForNextWeek(Room room, Map<LocalDateTime, Integer> history, LocalDateTime now) {
        LocalDate startDay = now.toLocalDate().plusDays(1);
        List<PredictionSlot> slots = new ArrayList<>(DAILY_RANGE_DAYS);
        for (int offset = 0; offset < DAILY_RANGE_DAYS; offset++) {
            LocalDate day = startDay.plusDays(offset);
            slots.add(aggregateDay(room, history, day));
        }
        return slots;
    }

    private PredictionSlot aggregateDay(Room room, Map<LocalDateTime, Integer> history, LocalDate day) {
        long occupancySum = 0L;
        long samplesSum = 0L;
        for (int hour = 0; hour < HOURS_PER_DAY; hour++) {
            LocalDateTime slotStart = LocalDateTime.of(day, LocalTime.of(hour, 0));
            PredictionSlot hourly = predictSlot(room, history, slotStart);
            occupancySum += hourly.predictedOccupancy();
            samplesSum += hourly.sampleSize();
        }
        int averageOccupancy = clampOccupancy((int) Math.round((double) occupancySum / HOURS_PER_DAY), room.getSeats());
        int utilizationPercent = room.getSeats() > 0
                ? (int) Math.round((averageOccupancy * 100.0) / room.getSeats())
                : 0;
        return new PredictionSlot(
                day.atStartOfDay(),
                averageOccupancy,
                utilizationPercent,
                toUtilizationLevel(utilizationPercent),
                (int) samplesSum
        );
    }

    /**
     * Finds a room by name within a building.
     *
     * @param building  the building to search in
     * @param roomName  the name of the room to find
     * @return an {@link Optional} containing the room, or empty if not found
     */
    Optional<Room> findRoom(Building building, String roomName) {
        Objects.requireNonNull(building);
        Objects.requireNonNull(roomName);
        return building.rooms().stream()
                .filter(room -> roomName.equals(room.getName()))
                .findFirst();
    }

    /**
     * Returns up to {@code limit} future time slots derived from the observed times in the history.
     * Slots are taken from the earliest future occurrences of the times already present in the history,
     * advancing day by day until enough slots are collected.
     *
     * @param history map of historical timestamps to occupancy counts
     * @param now     the reference point; only slots strictly after this instant are included
     * @param limit   the maximum number of slots to return
     * @return ordered list of upcoming prediction slot start times
     */
    List<LocalDateTime> nextPredictionSlots(Map<LocalDateTime, Integer> history, LocalDateTime now, int limit) {
        Objects.requireNonNull(history);
        Objects.requireNonNull(now);

        if (history.isEmpty() || limit <= 0) {
            return List.of();
        }

        Set<LocalTime> observedTimes = new TreeSet<>(history.keySet().stream()
                .map(LocalDateTime::toLocalTime)
                .toList());

        List<LocalDateTime> slots = new ArrayList<>();
        LocalDate dateCursor = now.toLocalDate();

        while (slots.size() < limit) {
            for (LocalTime time : observedTimes) {
                LocalDateTime candidate = LocalDateTime.of(dateCursor, time);
                if (candidate.isAfter(now)) {
                    slots.add(candidate);
                    if (slots.size() == limit) {
                        break;
                    }
                }
            }
            dateCursor = dateCursor.plusDays(1);
        }

        return slots;
    }

    /**
     * Produces a {@link PredictionSlot} for a specific future time slot by computing the average
     * occupancy from the best-matching subset of the history.
     * The matching strategy falls back from same-weekday-and-time, to same-time-across-days,
     * to the full history.
     *
     * @param room       the room being predicted
     * @param history    map of historical timestamps to occupancy counts
     * @param slotStart  the start of the time slot to predict
     * @return the prediction slot with estimated occupancy and utilisation data
     */
    PredictionSlot predictSlot(Room room, Map<LocalDateTime, Integer> history, LocalDateTime slotStart) {
        Objects.requireNonNull(room);
        Objects.requireNonNull(history);
        Objects.requireNonNull(slotStart);

        HistoricalSample sample = matchingWeekdayAndTime(history, slotStart)
                .or(() -> matchingTimeAcrossDays(history, slotStart))
                .orElseGet(() -> allHistory(history));

        int predictedOccupancy = clampOccupancy(average(sample.values()), room.getSeats());
        int utilizationPercent = room.getSeats() > 0
                ? (int) Math.round((predictedOccupancy * 100.0) / room.getSeats())
                : 0;

        return new PredictionSlot(
                slotStart,
                predictedOccupancy,
                utilizationPercent,
                toUtilizationLevel(utilizationPercent),
                sample.values().size()
        );
    }

    private Optional<HistoricalSample> matchingWeekdayAndTime(Map<LocalDateTime, Integer> history, LocalDateTime slotStart) {
        DayOfWeek targetDay = slotStart.getDayOfWeek();
        LocalTime targetTime = slotStart.toLocalTime();

        List<Integer> matches = history.entrySet().stream()
                .filter(entry -> entry.getKey().getDayOfWeek() == targetDay)
                .filter(entry -> entry.getKey().toLocalTime().equals(targetTime))
                .map(Map.Entry::getValue)
                .toList();

        return matches.isEmpty() ? Optional.empty() : Optional.of(new HistoricalSample(matches));
    }

    private Optional<HistoricalSample> matchingTimeAcrossDays(Map<LocalDateTime, Integer> history, LocalDateTime slotStart) {
        LocalTime targetTime = slotStart.toLocalTime();

        List<Integer> matches = history.entrySet().stream()
                .filter(entry -> entry.getKey().toLocalTime().equals(targetTime))
                .map(Map.Entry::getValue)
                .toList();

        return matches.isEmpty() ? Optional.empty() : Optional.of(new HistoricalSample(matches));
    }

    private HistoricalSample allHistory(Map<LocalDateTime, Integer> history) {
        List<Integer> values = history.entrySet().stream()
                .sorted(Comparator.comparing(Map.Entry::getKey))
                .map(Map.Entry::getValue)
                .toList();
        return new HistoricalSample(values);
    }

    private int average(List<Integer> values) {
        OptionalDouble average = values.stream()
                .mapToInt(Integer::intValue)
                .average();
        return (int) Math.round(average.orElse(0));
    }

    private int clampOccupancy(int occupancy, int seats) {
        int maxSeats = Math.max(seats, 0);
        return Math.min(Math.max(occupancy, 0), maxSeats);
    }

    private UtilizationLevel toUtilizationLevel(int utilizationPercent) {
        if (utilizationPercent >= 70) {
            return UtilizationLevel.HIGH;
        }
        if (utilizationPercent >= 40) {
            return UtilizationLevel.MEDIUM;
        }
        return UtilizationLevel.LOW;
    }

    private record HistoricalSample(List<Integer> values) {
        private HistoricalSample {
            values = List.copyOf(values);
        }
    }
}
