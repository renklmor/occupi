package ch.zhaw.it.pm3.occupi.database;

import ch.zhaw.it.pm3.occupi.database.jpa.BuildingEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.BuildingRepository;
import ch.zhaw.it.pm3.occupi.database.jpa.JpaDomainMapper;
import ch.zhaw.it.pm3.occupi.model.Building;
import ch.zhaw.it.pm3.occupi.storage.BuildingStorageAPI;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Database-backed implementation of {@link BuildingStorageAPI}.
 * Active under the {@code prod} Spring profile; persists building data via JPA.
 */
@Service
@Profile("prod")
public class DatabaseBuildingStorageAPI implements BuildingStorageAPI {

    private final BuildingRepository buildingRepository;

    /**
     * Creates a new storage API backed by the given JPA repository.
     *
     * @param buildingRepository the repository used to read and write building entities
     */
    public DatabaseBuildingStorageAPI(BuildingRepository buildingRepository) {
        this.buildingRepository = buildingRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Building> getBuildings() {
        return buildingRepository.findAll().stream()
                .map(JpaDomainMapper::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public void saveBuildings(List<Building> buildings) {
        if (buildings == null || buildings.isEmpty()) {
            // Never wipe the database when the in-memory snapshot is empty — that can
            // happen during startup before seeding or while the update loop is catching up.
            return;
        }

        buildingRepository.deleteAll();
        buildingRepository.flush();

        List<BuildingEntity> entities = buildings.stream()
                .map(JpaDomainMapper::toEntity)
                .toList();
        buildingRepository.saveAll(entities);
    }
}
