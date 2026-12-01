package ch.zhaw.it.pm3.occupi.database;

import ch.zhaw.it.pm3.occupi.database.jpa.BuildingEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.BuildingRepository;
import ch.zhaw.it.pm3.occupi.database.jpa.JpaDomainMapper;
import ch.zhaw.it.pm3.occupi.database.jpa.ReservationEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.ReservationRepository;
import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingJsonEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.SensorReadingJsonRepository;
import ch.zhaw.it.pm3.occupi.database.jpa.UsageHistoryEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.UsageHistoryRepository;
import ch.zhaw.it.pm3.occupi.model.Building;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Seeds the database with data from the bundled JSON files on first startup.
 * Runs only under the {@code prod} profile, after Flyway migrations have completed.
 * Skips seeding if buildings data is already present.
 */
@Component
@Profile("prod")
public class JsonDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(JsonDataSeeder.class);

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .findAndRegisterModules()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final BuildingRepository buildingRepository;
    private final ReservationRepository reservationRepository;
    private final UsageHistoryRepository usageHistoryRepository;
    private final SensorReadingJsonRepository sensorReadingJsonRepository;

    /**
     * Creates the seeder with all required repositories.
     *
     * @param buildingRepository          repository for building entities
     * @param reservationRepository       repository for reservation entities
     * @param usageHistoryRepository      repository for usage history entities
     * @param sensorReadingJsonRepository repository for JSON-sourced sensor reading entities
     */
    public JsonDataSeeder(BuildingRepository buildingRepository,
                          ReservationRepository reservationRepository,
                          UsageHistoryRepository usageHistoryRepository,
                          SensorReadingJsonRepository sensorReadingJsonRepository) {
        this.buildingRepository = buildingRepository;
        this.reservationRepository = reservationRepository;
        this.usageHistoryRepository = usageHistoryRepository;
        this.sensorReadingJsonRepository = sensorReadingJsonRepository;
    }

    /**
     * Seeds the database with data from the bundled JSON files.
     * Skips seeding if building data is already present.
     *
     * @param args application arguments (not used)
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (buildingRepository.count() > 0) {
            log.info("Database already seeded — skipping JSON import.");
            return;
        }
        log.info("Seeding database from JSON files...");
        seedBuildings();
        seedReservations();
        seedHistory();
        seedSensorData();
        log.info("Database seeding complete.");
    }

    private void seedBuildings() {
        try (InputStream is = new ClassPathResource("jsonData/buildingData/BuildingData.json").getInputStream()) {
            List<Building> buildings = MAPPER.readValue(is,
                    MAPPER.getTypeFactory().constructCollectionType(List.class, Building.class));
            List<BuildingEntity> entities = buildings.stream()
                    .map(JpaDomainMapper::toEntity)
                    .toList();
            buildingRepository.saveAll(entities);
            log.info("Seeded {} buildings.", entities.size());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to seed buildings", e);
        }
    }

    private void seedReservations() {
        try (InputStream is = new ClassPathResource("jsonData/reservationData/ReservationData.json").getInputStream()) {
            JsonNode root = MAPPER.readTree(is);
            List<ReservationEntity> entities = new ArrayList<>();
            for (JsonNode roomNode : root) {
                String roomId = roomNode.get("roomID").asText();
                for (JsonNode tw : roomNode.get("timeWindows")) {
                    LocalDateTime start = LocalDateTime.parse(tw.get("start").asText());
                    LocalDateTime end = LocalDateTime.parse(tw.get("end").asText());
                    entities.add(new ReservationEntity(roomId, start, end));
                }
            }
            reservationRepository.saveAll(entities);
            log.info("Seeded {} reservations.", entities.size());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to seed reservations", e);
        }
    }

    private void seedHistory() {
        try (InputStream is = new ClassPathResource("jsonData/historyData/HistoryData.json").getInputStream()) {
            JsonNode root = MAPPER.readTree(is);
            List<UsageHistoryEntity> entities = new ArrayList<>();
            for (JsonNode roomNode : root) {
                String roomId = roomNode.get("roomId").asText();
                for (JsonNode entry : roomNode.get("historyUsage")) {
                    LocalDateTime date = LocalDateTime.parse(entry.get("date").asText());
                    int occupancy = entry.get("occupancy").asInt();
                    entities.add(new UsageHistoryEntity(roomId, date, occupancy));
                }
            }
            usageHistoryRepository.saveAll(entities);
            log.info("Seeded {} history entries.", entities.size());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to seed history", e);
        }
    }

    private void seedSensorData() {
        try (InputStream is = new ClassPathResource("jsonData/sensorData/SensorData.json").getInputStream()) {
            JsonNode root = MAPPER.readTree(is);
            List<SensorReadingJsonEntity> entities = new ArrayList<>();
            for (JsonNode node : root) {
                String roomId = node.get("roomID").asText();
                int peopleInRoom = node.get("peopleInRoom").asInt();
                entities.add(new SensorReadingJsonEntity(roomId, peopleInRoom));
            }
            sensorReadingJsonRepository.saveAll(entities);
            log.info("Seeded {} sensor readings.", entities.size());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to seed sensor data", e);
        }
    }
}