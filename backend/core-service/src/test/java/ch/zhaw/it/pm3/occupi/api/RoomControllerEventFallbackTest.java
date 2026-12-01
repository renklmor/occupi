package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.database.jpa.EventRepository;
import ch.zhaw.it.pm3.occupi.model.BuildingInfo;
import ch.zhaw.it.pm3.occupi.model.Room;
import ch.zhaw.it.pm3.occupi.model.RoomEquipment;
import ch.zhaw.it.pm3.occupi.model.RoomState;
import ch.zhaw.it.pm3.occupi.model.RoomType;
import ch.zhaw.it.pm3.occupi.search.PaginatedSearchResult;
import ch.zhaw.it.pm3.occupi.search.SearchResultDTO;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomControllerEventFallbackTest {

    @Mock private BuildingController buildingController;
    @Mock private SensorAPI sensorAPI;
    @Mock private ObjectProvider<EventRepository> eventRepositoryProvider;
    @Mock private EventRepository eventRepository;

    private RoomController controller;

    @BeforeEach
    void setUp() {
        controller = new RoomController(buildingController, sensorAPI, eventRepositoryProvider);
    }

    @Test
    void getRooms_dbModeWithQuery_mergesEventMatchedRooms() {
        BuildingInfo info = new BuildingInfo("ZL", "ZL", "S", "8000", "Zurich", "IT");
        Room existingRoom = room("ZL_06.01");
        Room extraRoom = room("ZL_07.02");
        PaginatedSearchResult base = new PaginatedSearchResult(
                Map.of(info, new ArrayList<>(List.of(existingRoom))), 0, 1, 1, 10);
        PaginatedSearchResult merged = new PaginatedSearchResult(
                Map.of(info, new ArrayList<>(List.of(existingRoom, extraRoom))), 0, 1, 2, 10);

        when(buildingController.searchRoomsPaginated(any(), anyInt(), anyInt())).thenReturn(base);
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(eventRepository);
        when(eventRepository.findRoomNamesByEventQuery("hack")).thenReturn(List.of("ZL_06.01", "ZL_07.02"));
        when(buildingController.getSearchDTOsForRoomNames(List.of("ZL_07.02")))
                .thenReturn(List.of(new SearchResultDTO(info, extraRoom)));
        when(buildingController.paginateSearchResults(any(), anyInt(), anyInt())).thenReturn(merged);

        PaginatedSearchResult result = controller.getRooms("hack", null, null, null, null, 0, null, 0, 10);

        assertThat(result).isSameAs(merged);
        verify(buildingController).paginateSearchResults(any(), anyInt(), anyInt());
    }

    @Test
    void getRooms_dbModeWithQuery_butNoExtraMatches_returnsBaseResult() {
        BuildingInfo info = new BuildingInfo("ZL", "ZL", "S", "8000", "Zurich", "IT");
        Room existingRoom = room("ZL_06.01");
        PaginatedSearchResult base = new PaginatedSearchResult(
                Map.of(info, new ArrayList<>(List.of(existingRoom))), 0, 1, 1, 10);

        when(buildingController.searchRoomsPaginated(any(), anyInt(), anyInt())).thenReturn(base);
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(eventRepository);
        when(eventRepository.findRoomNamesByEventQuery("hack")).thenReturn(List.of("ZL_06.01"));

        PaginatedSearchResult result = controller.getRooms("hack", null, null, null, null, 0, null, 0, 10);

        assertThat(result).isSameAs(base);
        verify(buildingController, never()).paginateSearchResults(any(), anyInt(), anyInt());
    }

    @Test
    void getRooms_dbModeWithQuery_extraNamesButNoDtos_returnsBaseResult() {
        BuildingInfo info = new BuildingInfo("ZL", "ZL", "S", "8000", "Zurich", "IT");
        Room existingRoom = room("ZL_06.01");
        PaginatedSearchResult base = new PaginatedSearchResult(
                Map.of(info, new ArrayList<>(List.of(existingRoom))), 0, 1, 1, 10);

        when(buildingController.searchRoomsPaginated(any(), anyInt(), anyInt())).thenReturn(base);
        when(eventRepositoryProvider.getIfAvailable()).thenReturn(eventRepository);
        when(eventRepository.findRoomNamesByEventQuery("hack")).thenReturn(List.of("ghost-room"));
        when(buildingController.getSearchDTOsForRoomNames(List.of("ghost-room"))).thenReturn(List.of());

        PaginatedSearchResult result = controller.getRooms("hack", null, null, null, null, 0, null, 0, 10);

        assertThat(result).isSameAs(base);
        verify(buildingController, never()).paginateSearchResults(any(), anyInt(), anyInt());
    }

    @Test
    void getRooms_dbModeWithoutQuery_skipsEventFallback() {
        PaginatedSearchResult base = new PaginatedSearchResult(Map.of(), 0, 0, 0, 10);
        when(buildingController.searchRoomsPaginated(any(), anyInt(), anyInt())).thenReturn(base);
        lenient().when(eventRepositoryProvider.getIfAvailable()).thenReturn(eventRepository);

        PaginatedSearchResult result = controller.getRooms("   ", null, null, null, null, 0, null, 0, 10);

        assertThat(result).isSameAs(base);
        verify(eventRepository, never()).findRoomNamesByEventQuery(any());
    }

    private static Room room(String name) {
        return new Room(name, "6.OG", 0, 30, true, RoomState.FREE,
                new RoomEquipment(0, 0, Set.of()), new ArrayList<>(), "", RoomType.CLASS_ROOM);
    }
}
