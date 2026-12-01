package ch.zhaw.it.pm3.occupi.database.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data JPA repository for {@link UsageHistoryEntity} instances.
 * Provides standard CRUD operations on the {@code usage_history} table.
 */
public interface UsageHistoryRepository extends JpaRepository<UsageHistoryEntity, Integer> {

    /**
     * Returns all usage history entries for the given room, ordered by date ascending.
     *
     * @param roomId the identifier of the room to query
     * @return chronologically ordered list of history entries for that room
     */
    List<UsageHistoryEntity> findAllByRoomIdOrderByDateAsc(String roomId);
}
