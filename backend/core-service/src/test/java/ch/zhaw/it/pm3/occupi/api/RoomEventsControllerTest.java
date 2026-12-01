package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.auth.UserPermissionService;
import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.database.jpa.EventEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.EventRepository;
import ch.zhaw.it.pm3.occupi.database.jpa.RoomEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.RoomRepository;
import ch.zhaw.it.pm3.occupi.model.Event;
import ch.zhaw.it.pm3.occupi.model.RoomState;
import ch.zhaw.it.pm3.occupi.model.RoomType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomEventsControllerTest {

    private static final String CREATOR_USERNAME = "creator@zhaw.ch";
    private static final LocalDateTime START = LocalDateTime.of(2026, 5, 1, 10, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 5, 1, 12, 0);

    @Mock private BuildingController buildingController;
    @Mock private EventRepository eventRepository;
    @Mock private RoomRepository roomRepository;
    @Mock private ObjectProvider<EventRepository> eventRepositoryProvider;
    @Mock private ObjectProvider<RoomRepository> roomRepositoryProvider;
    @Mock private UserPermissionService userPermissionService;

    private RoomEventsController controller;
    private Authentication authentication;

    @BeforeEach
    void setUp() {
        controller = new RoomEventsController(buildingController, eventRepositoryProvider,
                roomRepositoryProvider, userPermissionService);
        authentication = new UsernamePasswordAuthenticationToken(CREATOR_USERNAME, null);
    }

    // ── getRoomEvents ────────────────────────────────────────────────────────

    @Test
    void getRoomEvents_dbModeReturnsMappedDtos() {
        RoomEntity room = new RoomEntity("ZL_06.01", "6", 0, 30, true,
                RoomState.FREE, 0, 0, "", RoomType.CLASS_ROOM);
        EventEntity entity = new EventEntity("Talk", "Java", START, END, List.of("java"), "owner@zhaw.ch");
        entity.setRoom(room);
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(eventRepository);
        when(eventRepository.findByRoomName("ZL_06.01")).thenReturn(List.of(entity));

        ResponseEntity<List<RoomEventsController.EventDTO>> response = controller.getRoomEvents("ZL_06.01");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).id()).isNotBlank();
        assertThat(response.getBody().get(0).title()).isEqualTo("Talk");
        assertThat(response.getBody().get(0).tags()).containsExactly("java");
    }

    @Test
    void getRoomEvents_simulationFallbackUsesBuildingController() {
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(null);
        Event event = new Event("Talk", "Java", START, END, List.of("java"), "owner@zhaw.ch");
        when(buildingController.getEventsForRoom("ZL_06.01")).thenReturn(List.of(event));

        ResponseEntity<List<RoomEventsController.EventDTO>> response = controller.getRoomEvents("ZL_06.01");

        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).id()).isNotBlank();
        assertThat(response.getBody().get(0).title()).isEqualTo("Talk");
    }

    // ── addRoomEvent ─────────────────────────────────────────────────────────

    @Test
    void addRoomEvent_blankTitle_returnsBadRequest() {
        ResponseEntity<?> response = addRoomEvent("ZL_06.01",
                request(" ", "d", START, END, List.of("t"), null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo("Title is required");
    }

    @Test
    void addRoomEvent_nullTitle_returnsBadRequest() {
        ResponseEntity<?> response = addRoomEvent("ZL_06.01",
                request(null, "d", START, END, List.of(), null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void addRoomEvent_missingDates_returnsBadRequest() {
        ResponseEntity<?> response = addRoomEvent("ZL_06.01",
                request("t", "d", null, END, List.of(), null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo("Start date and end date are required");
    }

    @Test
    void addRoomEvent_endBeforeStart_returnsBadRequestFromValidation() {
        ResponseEntity<?> response = addRoomEvent("ZL_06.01",
                request("Title", "d", END, START, List.of("t"), null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().toString()).contains("End date must be after start date");
    }

    @Test
    void addRoomEvent_dbMode_persistsAndReturnsDto() {
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(eventRepository);
        when(roomRepositoryProvider.getIfAvailable()).thenReturn(roomRepository);
        RoomEntity room = new RoomEntity("ZL_06.01", "6", 0, 30, true,
                RoomState.FREE, 0, 0, "", RoomType.CLASS_ROOM);
        when(roomRepository.findByName("ZL_06.01")).thenReturn(Optional.of(room));

        ResponseEntity<?> response = addRoomEvent("ZL_06.01",
                request("  Talk ", " Desc ", START, END, List.of("java"), " owner@zhaw.ch "));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(eventRepository).save(any(EventEntity.class));
        RoomEventsController.EventDTO dto = (RoomEventsController.EventDTO) response.getBody();
        assertThat(dto.title()).isEqualTo("Talk");
        assertThat(dto.description()).isEqualTo("Desc");
        assertThat(dto.contact()).isEqualTo("owner@zhaw.ch");
    }

    @Test
    void addRoomEvent_dbMode_roomMissing_returns404() {
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(eventRepository);
        when(roomRepositoryProvider.getIfAvailable()).thenReturn(roomRepository);
        when(roomRepository.findByName("missing")).thenReturn(Optional.empty());

        ResponseEntity<?> response = addRoomEvent("missing",
                request("Title", "d", START, END, List.of(), null));

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        verify(eventRepository, never()).save(any());
    }

    @Test
    void addRoomEvent_simulationFallback_addsToBuildingController() {
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(null);
        when(roomRepositoryProvider.getIfAvailable()).thenReturn(null);
        when(buildingController.addEventToRoom(eq("ZL_06.01"), any(Event.class))).thenReturn(true);

        ResponseEntity<?> response = addRoomEvent("ZL_06.01",
                request("Talk", null, START, END, null, null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(buildingController).addEventToRoom(eq("ZL_06.01"), any(Event.class));
    }

    @Test
    void addRoomEvent_simulationFallback_unknownRoom_returns404() {
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(null);
        when(buildingController.addEventToRoom(eq("ZL_06.01"), any(Event.class))).thenReturn(false);

        ResponseEntity<?> response = addRoomEvent("ZL_06.01",
                request("Talk", "d", START, END, List.of("tag"), null));

        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void addRoomEvent_deniedPermission_returnsForbiddenBeforeEventLogic() {
        when(userPermissionService.canCreateEvents(CREATOR_USERNAME)).thenReturn(false);

        ResponseEntity<?> response = controller.addRoomEvent("ZL_06.01",
                request("Talk", "d", START, END, List.of("tag"), null), authentication);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isEqualTo("You do not have permission to create events");
        verify(eventRepository, never()).save(any());
        verify(buildingController, never()).addEventToRoom(any(), any());
    }

    // ── deleteRoomEvent ───────────────────────────────────────────────────────

    @Test
    void deleteRoomEvent_dbMode_deletesMatchingEvent() {
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(eventRepository);
        RoomEntity room = new RoomEntity("ZL_06.01", "6", 0, 30, true,
                RoomState.FREE, 0, 0, "", RoomType.CLASS_ROOM);
        EventEntity entity = new EventEntity("Talk", "Java", START, END, List.of("java"), "owner@zhaw.ch");
        entity.setRoom(room);
        when(eventRepository.findByIdAndRoomName(7, "ZL_06.01")).thenReturn(Optional.of(entity));

        ResponseEntity<Void> response = controller.deleteRoomEvent("ZL_06.01", "7");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(eventRepository).delete(entity);
    }

    @Test
    void deleteRoomEvent_dbMode_invalidIdReturnsNotFound() {
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(eventRepository);

        ResponseEntity<Void> response = controller.deleteRoomEvent("ZL_06.01", "not-a-number");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        verify(eventRepository, never()).delete(any());
    }

    @Test
    void deleteRoomEvent_simulationMode_removesMatchingSyntheticId() {
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(null);
        Event event = new Event("Talk", "Java", START, END, List.of("java"), "owner@zhaw.ch");
        when(buildingController.getEventsForRoom("ZL_06.01")).thenReturn(List.of(event));
        String syntheticId = controller.getRoomEvents("ZL_06.01").getBody().get(0).id();
        when(buildingController.removeEventFromRoom("ZL_06.01", event)).thenReturn(true);

        ResponseEntity<Void> response = controller.deleteRoomEvent("ZL_06.01", syntheticId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(buildingController).removeEventFromRoom("ZL_06.01", event);
    }

    // ── getTopEventTags ──────────────────────────────────────────────────────

    @Test
    void getTopEventTags_dbMode_appliesLimitFromQueryResults() {
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(eventRepository);
        when(eventRepository.findTagsWithCount()).thenReturn(List.of(
                new Object[]{"java", 5L},
                new Object[]{"kotlin", 3L},
                new Object[]{"go", 1L}));

        ResponseEntity<List<RoomEventsController.TagFrequencyDTO>> response = controller.getTopEventTags(2);

        assertThat(response.getBody()).hasSize(2);
        assertThat(response.getBody().get(0).tag()).isEqualTo("java");
        assertThat(response.getBody().get(0).count()).isEqualTo(5L);
    }

    @Test
    void getTopEventTags_dbMode_limitClampedToOne() {
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(eventRepository);
        when(eventRepository.findTagsWithCount()).thenReturn(List.of(
                new Object[]{"java", 5L},
                new Object[]{"kotlin", 3L}));

        ResponseEntity<List<RoomEventsController.TagFrequencyDTO>> response = controller.getTopEventTags(0);

        assertThat(response.getBody()).hasSize(1);
    }

    @Test
    void getTopEventTags_simulationFallback_aggregatesAndSortsByFrequency() {
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(null);
        Event a = new Event("a", "d", START, END, List.of("java", "kotlin"), null);
        Event b = new Event("b", "d", START, END, List.of("java"), null);
        Event c = new Event("c", "d", START, END, List.of("kotlin", "java"), null);
        when(buildingController.getAllEvents()).thenReturn(List.of(a, b, c));

        ResponseEntity<List<RoomEventsController.TagFrequencyDTO>> response = controller.getTopEventTags(5);

        assertThat(response.getBody()).hasSize(2);
        assertThat(response.getBody().get(0).tag()).isEqualTo("java");
        assertThat(response.getBody().get(0).count()).isEqualTo(3L);
        assertThat(response.getBody().get(1).tag()).isEqualTo("kotlin");
        assertThat(response.getBody().get(1).count()).isEqualTo(2L);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private static RoomEventsController.CreateEventRequest request(String title, String description,
                                                                   LocalDateTime start, LocalDateTime end,
                                                                   List<String> tags, String contact) {
        return new RoomEventsController.CreateEventRequest(title, description, start, end, tags, contact);
    }

    private ResponseEntity<?> addRoomEvent(String roomName, RoomEventsController.CreateEventRequest request) {
        when(userPermissionService.canCreateEvents(CREATOR_USERNAME)).thenReturn(true);
        return controller.addRoomEvent(roomName, request, authentication);
    }
}
