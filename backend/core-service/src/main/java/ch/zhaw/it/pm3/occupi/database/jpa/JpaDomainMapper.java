package ch.zhaw.it.pm3.occupi.database.jpa;

import ch.zhaw.it.pm3.occupi.model.Building;
import ch.zhaw.it.pm3.occupi.model.BuildingInfo;
import ch.zhaw.it.pm3.occupi.model.Event;
import ch.zhaw.it.pm3.occupi.model.Room;
import ch.zhaw.it.pm3.occupi.model.RoomEquipment;
import ch.zhaw.it.pm3.occupi.model.RoomInfrastructure;
import ch.zhaw.it.pm3.occupi.model.RoomState;
import ch.zhaw.it.pm3.occupi.model.RoomType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Utility class that converts between JPA entities and domain model objects.
 * <p>
 * All methods are static; the class cannot be instantiated.
 */
@SuppressWarnings("null")
public final class JpaDomainMapper {

    private JpaDomainMapper() {
    }

    /**
     * Converts a {@link BuildingEntity} to its domain model counterpart {@link Building}.
     *
     * @param entity the JPA entity to convert (must not be {@code null})
     * @return the corresponding {@link Building} domain object
     */
    public static Building toDomain(BuildingEntity entity) {
        BuildingInfo buildingInfo = new BuildingInfo(
                entity.getShortName(),
                entity.getFullName(),
                entity.getStreet(),
                entity.getPostcode(),
                entity.getCity(),
                entity.getDepartment()
        );

        Set<String> floors = new LinkedHashSet<>(entity.getFloors());
        List<Room> rooms = entity.getRooms().stream()
                .map(JpaDomainMapper::toDomain)
                .toList();
        return new Building(buildingInfo, floors, rooms);
    }

    /**
     * Converts a {@link Building} domain object to a {@link BuildingEntity} ready for persistence.
     *
     * @param building the domain object to convert (must not be {@code null})
     * @return the corresponding {@link BuildingEntity}
     */
    public static BuildingEntity toEntity(Building building) {
        BuildingInfo info = building.buildingInfo();
        BuildingEntity entity = new BuildingEntity(
                info.shortName(),
                info.fullName(),
                info.street(),
                info.postcode(),
                info.city(),
                info.department()
        );
        entity.setFloors(building.floors());
        building.rooms().forEach(room -> entity.addRoom(toEntity(room)));
        return entity;
    }

    private static Room toDomain(RoomEntity entity) {
        Set<RoomInfrastructure> infrastructure = new LinkedHashSet<>(entity.getInfrastructure());
        RoomEquipment equipment = new RoomEquipment(entity.getWallplugs(), entity.getWifiQuality(), infrastructure);
        List<Event> currentEvents = entity.getEvents().stream()
                .map(JpaDomainMapper::toDomain)
                .toList();
        RoomState status = entity.getStatus();
        RoomType roomType = entity.getRoomType();
        return new Room(
                entity.getName(),
                entity.getFloor(),
                entity.getOccupancy(),
                entity.getSeats(),
                entity.isAccessible(),
                status,
                equipment,
                currentEvents,
                entity.getDescription(),
                roomType
        );
    }

    private static RoomEntity toEntity(Room room) {
        RoomEquipment equipment = room.getEquipment();
        RoomEntity entity = new RoomEntity(
                room.getName(),
                room.getFloor(),
                room.getOccupancy(),
                room.getSeats(),
                room.isAccessible(),
                room.getStatus(),
                equipment == null ? 0 : equipment.wallplugs(),
                equipment == null ? 0 : equipment.wifiQuality(),
                room.getDescription(),
                room.getRoomType()
        );
        if (equipment != null) {
            entity.setInfrastructure(equipment.roomInfrastructure());
        }
        room.getCurrentEvents().forEach(event -> entity.addEvent(toEntity(event)));
        return entity;
    }

    private static Event toDomain(EventEntity entity) {
        return new Event(
                entity.getTitle(),
                entity.getDescription(),
                entity.getStartDate(),
                entity.getEndDate(),
                new ArrayList<>(entity.getTags()),
                entity.getContact()
        );
    }

    /**
     * Converts an {@link EventEntity} to its domain model counterpart {@link Event}.
     * Public entry point used by controllers that query events directly via {@code EventRepository}.
     *
     * @param entity the JPA entity to convert (must not be {@code null})
     * @return the corresponding {@link Event} domain object
     */
    public static Event toDomainEvent(EventEntity entity) {
        return toDomain(entity);
    }

    private static EventEntity toEntity(Event event) {
        return new EventEntity(
                event.title(),
                event.description(),
                event.startDate(),
                event.endDate(),
                event.tags(),
                event.contact()
        );
    }
}
