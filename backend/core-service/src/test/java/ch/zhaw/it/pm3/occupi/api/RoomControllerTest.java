package ch.zhaw.it.pm3.occupi.api;

import ch.zhaw.it.pm3.occupi.controllers.BuildingController;
import ch.zhaw.it.pm3.occupi.database.jpa.EventRepository;
import ch.zhaw.it.pm3.occupi.model.RoomInfrastructure;
import ch.zhaw.it.pm3.occupi.model.RoomType;
import ch.zhaw.it.pm3.occupi.search.FilterCriteriaDTO;
import ch.zhaw.it.pm3.occupi.search.PaginatedSearchResult;
import ch.zhaw.it.pm3.occupi.sensors.api.SensorAPI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoomControllerTest {

    @Mock private BuildingController buildingController;
    @Mock private SensorAPI sensorAPI;
    @Mock private ObjectProvider<EventRepository> eventRepositoryProvider;

    private RoomController controller;
    private final PaginatedSearchResult emptyResult =
            new PaginatedSearchResult(Map.of(), 0, 0, 0, 10);

    @BeforeEach
    void setUp() {
        controller = new RoomController(buildingController, sensorAPI, eventRepositoryProvider);
        lenient().when(buildingController.searchRoomsPaginated(any(), anyInt(), anyInt())).thenReturn(emptyResult);
    }

    @Test
    void getRooms_noFilters_passesBlanksToController() {
        controller.getRooms(null, null, null, null, null, 0, null, 0, 10);

        var captor = ArgumentCaptor.forClass(FilterCriteriaDTO.class);
        verify(buildingController).searchRoomsPaginated(captor.capture(), anyInt(), anyInt());
        FilterCriteriaDTO criteria = captor.getValue();
        assertThat(criteria.searchQuery()).isEmpty();
        assertThat(criteria.city()).isNull();
        assertThat(criteria.building()).isNull();
        assertThat(criteria.roomType()).isNull();
        assertThat(criteria.floor()).isNull();
        assertThat(criteria.capacity()).isZero();
        assertThat(criteria.infrastructure()).isEmpty();
    }

    @Test
    void getRooms_withQuery_passesQueryThrough() {
        controller.getRooms("meeting", null, null, null, null, 0, null, 0, 10);

        var captor = ArgumentCaptor.forClass(FilterCriteriaDTO.class);
        verify(buildingController).searchRoomsPaginated(captor.capture(), anyInt(), anyInt());
        assertThat(captor.getValue().searchQuery()).isEqualTo("meeting");
    }

    @Test
    void getRooms_withRoomTypeAndFloor_passesFilters() {
        controller.getRooms(null, "Zurich", "TechBuilding", RoomType.CLASS_ROOM, "3", 20,
                List.of(RoomInfrastructure.PROJECTOR), 0, 10);

        var captor = ArgumentCaptor.forClass(FilterCriteriaDTO.class);
        verify(buildingController).searchRoomsPaginated(captor.capture(), anyInt(), anyInt());
        FilterCriteriaDTO criteria = captor.getValue();
        assertThat(criteria.city()).isEqualTo("Zurich");
        assertThat(criteria.building()).isEqualTo("TechBuilding");
        assertThat(criteria.roomType()).isEqualTo(RoomType.CLASS_ROOM);
        assertThat(criteria.floor()).isEqualTo("3");
        assertThat(criteria.capacity()).isEqualTo(20);
        assertThat(criteria.infrastructure()).contains(RoomInfrastructure.PROJECTOR);
    }

    @Test
    void getRooms_blankStringFilters_convertedToNull() {
        controller.getRooms(null, "  ", "", null, " ", 0, null, 0, 10);

        var captor = ArgumentCaptor.forClass(FilterCriteriaDTO.class);
        verify(buildingController).searchRoomsPaginated(captor.capture(), anyInt(), anyInt());
        FilterCriteriaDTO criteria = captor.getValue();
        assertThat(criteria.city()).isNull();
        assertThat(criteria.building()).isNull();
        assertThat(criteria.floor()).isNull();
    }

    @Test
    void getRooms_negativeCapacity_clampedToZero() {
        controller.getRooms(null, null, null, null, null, -5, null, 0, 10);

        var captor = ArgumentCaptor.forClass(FilterCriteriaDTO.class);
        verify(buildingController).searchRoomsPaginated(captor.capture(), anyInt(), anyInt());
        assertThat(captor.getValue().capacity()).isZero();
    }

    @Test
    void getRooms_emptyInfrastructureList_usesEmptyEnumSet() {
        controller.getRooms(null, null, null, null, null, 0, List.of(), 0, 10);

        var captor = ArgumentCaptor.forClass(FilterCriteriaDTO.class);
        verify(buildingController).searchRoomsPaginated(captor.capture(), anyInt(), anyInt());
        assertThat(captor.getValue().infrastructure()).isEqualTo(EnumSet.noneOf(RoomInfrastructure.class));
    }

    @Test
    void getRealSensorRoomIds_delegatesToSensorApi() {
        when(sensorAPI.getKnownRoomIds()).thenReturn(List.of("O6.16", "O6.17"));

        List<String> result = controller.getRealSensorRoomIds();

        assertThat(result).containsExactly("O6.16", "O6.17");
        verify(sensorAPI).getKnownRoomIds();
    }

    @Test
    void getRealSensorRoomIds_noData_returnsEmptyList() {
        when(sensorAPI.getKnownRoomIds()).thenReturn(List.of());

        List<String> result = controller.getRealSensorRoomIds();

        assertThat(result).isEmpty();
    }
}
