package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.auth.UserPermissionService;
import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.database.jpa.EventEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.EventRepository;
import ch.zhaw.it.pm3.occupi.database.jpa.JpaDomainMapper;
import ch.zhaw.it.pm3.occupi.database.jpa.RoomEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.RoomRepository;
import ch.zhaw.it.pm3.occupi.model.Event;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * REST controller that exposes event endpoints for a specific room.
 * <p>
 * In <b>production</b> (real DataSource available) events are read and written
 * directly via {@link EventRepository} and {@link RoomRepository}, so they
 * persist across restarts and are not tied to the in-memory building cache.
 * <p>
 * In <b>simulation / mock</b> mode (no DataSource bean) the controller falls
 * back to {@link BuildingController}, which keeps events in-memory only.
 */
@SuppressWarnings("null")
@RestController
@RequestMapping({"/api", "/api/v1"})
public class RoomEventsController {

    private final BuildingController buildingController;
    private final ObjectProvider<EventRepository> eventRepositoryProvider;
    private final ObjectProvider<RoomRepository> roomRepositoryProvider;
    private final UserPermissionService userPermissionService;

    public RoomEventsController(BuildingController buildingController,
                                ObjectProvider<EventRepository> eventRepositoryProvider,
                                ObjectProvider<RoomRepository> roomRepositoryProvider,
                                UserPermissionService userPermissionService) {
        this.buildingController = buildingController;
        this.eventRepositoryProvider = eventRepositoryProvider;
        this.roomRepositoryProvider = roomRepositoryProvider;
        this.userPermissionService = userPermissionService;
    }

    /**
     * Returns all events for the given room.
     * <p>
     * Prod: queries the {@code events} table directly.<br>
     * Simulation: returns the in-memory event list from {@link BuildingController}.
     *
     * @param roomName URL-encoded room name
     * @return list of event DTOs
     */
    @GetMapping("/rooms/{roomName}/events")
    @Transactional(readOnly = true)
    public ResponseEntity<List<EventDTO>> getRoomEvents(@PathVariable String roomName) {
        EventRepository eventRepo = eventRepositoryProvider.getIfAvailable();
        if (eventRepo != null) {
            List<EventDTO> dtos = eventRepo.findByRoomName(roomName).stream()
                    .map(EventDTO::from)
                    .toList();
            return ResponseEntity.ok(dtos);
        }

        // Simulation fallback
        List<Event> events = buildingController.getEventsForRoom(roomName);
        return ResponseEntity.ok(events.stream().map(EventDTO::from).toList());
    }

    /**
     * Adds a new event to the given room.
     * <p>
     * Prod: looks up the room entity by name and persists the event directly.<br>
     * Simulation: delegates to {@link BuildingController#addEventToRoom}.
     *
     * @param roomName URL-encoded room name
     * @param request  event creation payload
     * @param authentication current authenticated user; used only to enforce
     *                       DENY_CREATE_EVENTS before the existing event logic runs
     * @return the created event DTO, or an error response
     */
    @PostMapping("/rooms/{roomName}/events")
    @Transactional
    public ResponseEntity<Object> addRoomEvent(
            @PathVariable String roomName,
            @RequestBody CreateEventRequest request,
            Authentication authentication) {

        if (!userPermissionService.canCreateEvents(actorUsername(authentication))) {
            return ResponseEntity.status(403).body("You do not have permission to create events");
        }

        if (request == null) {
            return ResponseEntity.badRequest().body("Event payload is required");
        }
        if (request.title() == null || request.title().isBlank()) {
            return ResponseEntity.badRequest().body("Title is required");
        }
        if (request.startDate() == null || request.endDate() == null) {
            return ResponseEntity.badRequest().body("Start date and end date are required");
        }

        Event event;
        try {
            event = new Event(
                    request.title().strip(),
                    request.description() != null ? request.description().strip() : null,
                    request.startDate(),
                    request.endDate(),
                    request.tags() != null ? request.tags() : List.of(),
                    request.contact() != null ? request.contact().strip() : null
            );
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }

        EventRepository eventRepo = eventRepositoryProvider.getIfAvailable();
        RoomRepository roomRepo = roomRepositoryProvider.getIfAvailable();

        if (eventRepo != null && roomRepo != null) {
            Optional<RoomEntity> roomEntity = roomRepo.findByName(roomName);
            if (roomEntity.isEmpty()) {
                return ResponseEntity.status(404).body("Room not found: " + roomName);
            }
            EventEntity entity = new EventEntity(
                    event.title(), event.description(),
                    event.startDate(), event.endDate(), event.tags(), event.contact()
            );
            entity.setRoom(roomEntity.get());
            EventEntity saved = eventRepo.save(entity);
            return ResponseEntity.ok(EventDTO.from(saved == null ? entity : saved));
        }

        // Simulation fallback
        boolean added = buildingController.addEventToRoom(roomName, event);
        if (!added) {
            return ResponseEntity.status(404).body("Room not found: " + roomName);
        }
        return ResponseEntity.ok(EventDTO.from(event));
    }

    /**
     * Deletes an event from a room. The route is under the admin API prefix and
     * is protected by the global admin security matcher.
     *
     * @param roomName URL-encoded room name
     * @param eventId persisted database id, or a synthetic id in simulation mode
     * @return 204 when the event was deleted, or 404 when it was not found in that room
     */
    @DeleteMapping("/admin/rooms/{roomName}/events/{eventId}")
    @Transactional
    public ResponseEntity<Void> deleteRoomEvent(@PathVariable String roomName, @PathVariable String eventId) {
        EventRepository eventRepo = eventRepositoryProvider.getIfAvailable();
        if (eventRepo != null) {
            Optional<Integer> parsedId = parseEventId(eventId);
            if (parsedId.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            Optional<EventEntity> event = eventRepo.findByIdAndRoomName(parsedId.get(), roomName);
            if (event.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            eventRepo.delete(event.get());
            return ResponseEntity.noContent().build();
        }

        Optional<Event> event = buildingController.getEventsForRoom(roomName).stream()
                .filter(candidate -> syntheticEventId(candidate).equals(eventId))
                .findFirst();
        if (event.isEmpty() || !buildingController.removeEventFromRoom(roomName, event.get())) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    private String actorUsername(Authentication authentication) {
        return authentication == null ? null : authentication.getName();
    }

    private Optional<Integer> parseEventId(String eventId) {
        try {
            return Optional.of(Integer.valueOf(eventId));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static String syntheticEventId(Event event) {
        String identity = String.join("\u001F",
                event.title(),
                String.valueOf(event.description()),
                String.valueOf(event.startDate()),
                String.valueOf(event.endDate()),
                String.join("\u001E", event.tags()),
                String.valueOf(event.contact()));
        return UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)).toString();
    }

    record EventDTO(String id, String title, String description,
                    LocalDateTime startDate, LocalDateTime endDate,
                    List<String> tags, String contact) {

        static EventDTO from(Event event) {
            return from(syntheticEventId(event), event);
        }

        static EventDTO from(EventEntity entity) {
            Event event = JpaDomainMapper.toDomainEvent(entity);
            String id = entity.getId() == null
                    ? syntheticEventId(event)
                    : entity.getId().toString();
            return from(id, event);
        }

        private static EventDTO from(String id, Event event) {
            return new EventDTO(
                    id,
                    event.title(),
                    event.description(),
                    event.startDate(),
                    event.endDate(),
                    event.tags(),
                    event.contact()
            );
        }
    }

    record CreateEventRequest(String title, String description,
                              LocalDateTime startDate, LocalDateTime endDate,
                              List<String> tags, String contact) {}

    /**
     * Returns the most frequently used event tags across all rooms, ordered by usage count.
     * <p>
     * Prod: aggregated via a single JPQL query on {@code EventRepository}.<br>
     * Simulation: aggregated from the in-memory event store in {@link BuildingController}.
     *
     * @param limit maximum number of tags to return (default: 5)
     * @return list of tag frequency DTOs, ordered descending by count
     */
    @GetMapping("/events/tags")
    @Transactional(readOnly = true)
    public ResponseEntity<List<TagFrequencyDTO>> getTopEventTags(
            @RequestParam(defaultValue = "5") int limit) {

        EventRepository eventRepo = eventRepositoryProvider.getIfAvailable();
        if (eventRepo != null) {
            List<TagFrequencyDTO> tags = eventRepo.findTagsWithCount().stream()
                    .limit(Math.max(1, limit))
                    .map(row -> new TagFrequencyDTO((String) row[0], (Long) row[1]))
                    .toList();
            return ResponseEntity.ok(tags);
        }

        // Simulation fallback: aggregate from in-memory events
        Map<String, Long> freq = new HashMap<>();
        buildingController.getAllEvents().forEach(e ->
                e.tags().forEach(tag -> freq.merge(tag, 1L, Long::sum)));

        List<TagFrequencyDTO> tags = freq.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(Math.max(1, limit))
                .map(entry -> new TagFrequencyDTO(entry.getKey(), entry.getValue()))
                .toList();
        return ResponseEntity.ok(tags);
    }

    record TagFrequencyDTO(String tag, long count) {}
}
