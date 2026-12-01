package ch.zhaw.it.pm3.occupi.database;

import ch.zhaw.it.pm3.occupi.database.jpa.BuildingEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.BuildingRepository;
import ch.zhaw.it.pm3.occupi.database.jpa.JpaDomainMapper;
import ch.zhaw.it.pm3.occupi.model.Building;
import ch.zhaw.it.pm3.occupi.model.BuildingInfo;
import ch.zhaw.it.pm3.occupi.model.Room;
import ch.zhaw.it.pm3.occupi.model.RoomEquipment;
import ch.zhaw.it.pm3.occupi.model.RoomInfrastructure;
import ch.zhaw.it.pm3.occupi.model.RoomState;
import ch.zhaw.it.pm3.occupi.model.RoomType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseBuildingStorageAPITest {

    @Mock
    private BuildingRepository buildingRepository;

    private DatabaseBuildingStorageAPI api;

    @BeforeEach
    void setUp() {
        api = new DatabaseBuildingStorageAPI(buildingRepository);
    }

    @Test
    void getBuildings_mapsRepositoryEntitiesToDomain() {
        Building source = createTestBuildings().getFirst();
        BuildingEntity entity = JpaDomainMapper.toEntity(source);
        when(buildingRepository.findAll()).thenReturn(List.of(entity));

        List<Building> loaded = api.getBuildings();

        assertEquals(1, loaded.size());
        assertEquals("ZL", loaded.getFirst().buildingInfo().shortName());
        assertEquals(1, loaded.getFirst().rooms().size());
        assertEquals("ZL_06.01", loaded.getFirst().rooms().getFirst().getName());
    }

    @Test
    void saveBuildings_deletesAndPersistsMappedEntities() {
        api.saveBuildings(createTestBuildings());

        verify(buildingRepository).deleteAll();
        verify(buildingRepository).flush();
        verify(buildingRepository).saveAll(anyList());
    }

    @Test
    void getBuildings_emptyRepository_returnsEmptyList() {
        when(buildingRepository.findAll()).thenReturn(List.of());
        assertTrue(api.getBuildings().isEmpty());
    }

    private List<Building> createTestBuildings() {
        Room room = new Room("ZL_06.01", "6.OG", 0, 30, true, RoomState.FREE,
                new RoomEquipment(10, 5, Set.of(RoomInfrastructure.PROJECTOR)),
                new ArrayList<>(), "A test room", RoomType.CLASS_ROOM);

        BuildingInfo info = new BuildingInfo("ZL", "ZL (Lagerstrasse)", "Lagerstrasse 41", "8004", "Zurich", "IT");
        Building building = new Building(info, new HashSet<>(Set.of("6.OG", "7.OG")), new ArrayList<>(List.of(room)));
        return new ArrayList<>(List.of(building));
    }
}
