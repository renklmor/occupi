package ch.zhaw.it.pm3.occupi.rating;

import ch.zhaw.it.pm3.occupi.auth.UserEntity;
import ch.zhaw.it.pm3.occupi.auth.UserRepository;
import ch.zhaw.it.pm3.occupi.database.jpa.RoomEntity;
import ch.zhaw.it.pm3.occupi.database.jpa.RoomRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;

/**
 * REST controller for multi-criteria room ratings.
 *
 * <p>Each authenticated user can leave at most one rating per room, scoring
 * five criteria (quietness, comfort, brightness, air quality, temperature)
 * from 1 to 5. Re-rating overwrites the previous rating. The per-room aggregate
 * exposes the average of each criterion plus an overall score, defined as the
 * mean of the five criterion averages.
 *
 * <p>Endpoints are served under both {@code /api} and {@code /api/v1}, matching
 * the rest of the API. When the application runs without a database
 * (simulation/guest mode) the read endpoint returns an empty summary and the
 * write endpoints report {@code 503 Service Unavailable}.
 */
@RestController
@RequestMapping({"/api", "/api/v1"})
public class RatingController {

    private static final int MIN_SCORE = 1;
    private static final int MAX_SCORE = 5;
    private static final int CRITERIA_COUNT = 5;

    private final ObjectProvider<RatingRepository> ratingRepoProvider;
    private final ObjectProvider<RoomRepository>   roomRepoProvider;
    private final UserRepository userRepository;

    /**
     * @param ratingRepoProvider provider for the rating repository (absent without a DB)
     * @param roomRepoProvider   provider for the room repository (absent without a DB)
     * @param userRepository     repository used to resolve the authenticated user
     */
    public RatingController(ObjectProvider<RatingRepository> ratingRepoProvider,
                            ObjectProvider<RoomRepository> roomRepoProvider,
                            UserRepository userRepository) {
        this.ratingRepoProvider = ratingRepoProvider;
        this.roomRepoProvider   = roomRepoProvider;
        this.userRepository     = userRepository;
    }

    /**
     * Returns the aggregate rating for a room plus, if the caller is
     * authenticated, their own scores.
     *
     * @param roomName the room to summarise
     * @param auth     the current authentication principal
     * @return {@code 200 OK} with a {@link RatingSummaryDTO} (empty when there
     *         are no ratings or no database is available)
     */
    @GetMapping("/rooms/{roomName}/ratings")
    @Transactional(readOnly = true)
    public ResponseEntity<RatingSummaryDTO> getRatings(@PathVariable String roomName,
                                                       Authentication auth) {
        RatingRepository repo = ratingRepoProvider.getIfAvailable();
        if (repo == null) return ResponseEntity.ok(RatingSummaryDTO.empty()); // simulation fallback

        List<RatingEntity> ratings = repo.findByRoomName(roomName);

        CriteriaScores myRating = resolveUser(auth)
                .flatMap(user -> repo.findByRoomNameAndUsername(roomName, user.getUsername()))
                .map(CriteriaScores::from)
                .orElse(null);

        return ResponseEntity.ok(RatingSummaryDTO.from(ratings, myRating));
    }

    /**
     * Creates or updates the authenticated user's rating for a room.
     *
     * @param roomName the room being rated
     * @param req      the five criterion scores
     * @param auth     the current authentication principal
     * @return {@code 200 OK} with the refreshed {@link RatingSummaryDTO};
     *         {@code 400} for out-of-range scores, {@code 401} if unauthenticated,
     *         {@code 404} if the room does not exist, {@code 503} without a database
     */
    @PostMapping("/rooms/{roomName}/ratings")
    @Transactional
    public ResponseEntity<Object> submitRating(@PathVariable String roomName,
                                               @RequestBody CriteriaScores req,
                                               Authentication auth) {
        Optional<String> validationError = validate(req);
        if (validationError.isPresent())
            return ResponseEntity.badRequest().body(validationError.get());

        Optional<UserEntity> userOpt = resolveUser(auth);
        if (userOpt.isEmpty())
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        RatingRepository ratingRepo = ratingRepoProvider.getIfAvailable();
        RoomRepository   roomRepo   = roomRepoProvider.getIfAvailable();
        if (ratingRepo == null || roomRepo == null)
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Ratings require database mode");

        Optional<RoomEntity> roomOpt = roomRepo.findByName(roomName);
        if (roomOpt.isEmpty())
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Room not found");

        UserEntity user = userOpt.get();
        RatingEntity entity = ratingRepo
                .findByRoomNameAndUsername(roomName, user.getUsername())
                .orElseGet(() -> new RatingEntity(roomOpt.get(), user,
                        req.quietness(), req.comfort(), req.brightness(),
                        req.airQuality(), req.temperature()));
        entity.setScores(req.quietness(), req.comfort(), req.brightness(),
                req.airQuality(), req.temperature());
        ratingRepo.save(entity);

        List<RatingEntity> all = ratingRepo.findByRoomName(roomName);
        return ResponseEntity.ok(RatingSummaryDTO.from(all, CriteriaScores.from(entity)));
    }

    /**
     * Removes the authenticated user's own rating for a room, if present.
     *
     * @param roomName the room whose rating should be removed
     * @param auth     the current authentication principal
     * @return {@code 200 OK} with the refreshed {@link RatingSummaryDTO};
     *         {@code 401} if unauthenticated, {@code 503} without a database
     */
    @DeleteMapping("/rooms/{roomName}/ratings")
    @Transactional
    public ResponseEntity<Object> deleteOwnRating(@PathVariable String roomName,
                                                  Authentication auth) {
        Optional<UserEntity> userOpt = resolveUser(auth);
        if (userOpt.isEmpty())
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        RatingRepository repo = ratingRepoProvider.getIfAvailable();
        if (repo == null)
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();

        repo.findByRoomNameAndUsername(roomName, userOpt.get().getUsername())
                .ifPresent(repo::delete);

        List<RatingEntity> all = repo.findByRoomName(roomName);
        return ResponseEntity.ok(RatingSummaryDTO.from(all, null));
    }

    private Optional<String> validate(CriteriaScores req) {
        if (req == null) return Optional.of("Rating payload is required");
        int[] values = {req.quietness(), req.comfort(), req.brightness(),
                req.airQuality(), req.temperature()};
        for (int value : values) {
            if (value < MIN_SCORE || value > MAX_SCORE)
                return Optional.of("Each criterion must be between "
                        + MIN_SCORE + " and " + MAX_SCORE);
        }
        return Optional.empty();
    }

    private Optional<UserEntity> resolveUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return Optional.empty();
        return userRepository.findByUsername(auth.getName());
    }

    /** The five criterion scores; serves as the request body and as "my rating". */
    record CriteriaScores(int quietness, int comfort, int brightness,
                          int airQuality, int temperature) {
        static CriteriaScores from(RatingEntity e) {
            return new CriteriaScores(e.getQuietness(), e.getComfort(),
                    e.getBrightness(), e.getAirQuality(), e.getTemperature());
        }
    }

    /** Per-criterion averages for a room (0 when there are no ratings). */
    record CriteriaAverages(double quietness, double comfort, double brightness,
                            double airQuality, double temperature) {}

    /**
     * Aggregate rating view for a room.
     *
     * @param overall  mean of the five criterion averages, rounded to one decimal
     * @param averages per-criterion averages, each rounded to one decimal
     * @param count    number of ratings the aggregate is based on
     * @param myRating the requesting user's own scores, or {@code null}
     */
    record RatingSummaryDTO(double overall, CriteriaAverages averages,
                            long count, CriteriaScores myRating) {

        static RatingSummaryDTO empty() {
            return new RatingSummaryDTO(0, new CriteriaAverages(0, 0, 0, 0, 0), 0, null);
        }

        static RatingSummaryDTO from(List<RatingEntity> ratings, CriteriaScores myRating) {
            if (ratings.isEmpty()) {
                return new RatingSummaryDTO(0, new CriteriaAverages(0, 0, 0, 0, 0), 0, myRating);
            }
            double quietness   = avg(ratings, RatingEntity::getQuietness);
            double comfort     = avg(ratings, RatingEntity::getComfort);
            double brightness  = avg(ratings, RatingEntity::getBrightness);
            double airQuality  = avg(ratings, RatingEntity::getAirQuality);
            double temperature = avg(ratings, RatingEntity::getTemperature);
            double overall = round(
                    (quietness + comfort + brightness + airQuality + temperature) / CRITERIA_COUNT);
            CriteriaAverages averages = new CriteriaAverages(
                    round(quietness), round(comfort), round(brightness),
                    round(airQuality), round(temperature));
            return new RatingSummaryDTO(overall, averages, ratings.size(), myRating);
        }

        private static double avg(List<RatingEntity> ratings, ToIntFunction<RatingEntity> field) {
            return ratings.stream().mapToInt(field).average().orElse(0);
        }

        private static double round(double value) {
            return Math.round(value * 10.0) / 10.0;
        }
    }
}