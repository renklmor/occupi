/**
 * Multi-criteria room rating feature for authenticated users.
 * <p>
 * Lets each user score a room on five criteria (quietness, comfort, brightness,
 * air quality, temperature) from 1 to 5, with at most one rating per user and
 * room (re-rating overwrites). The per-room aggregate exposes each criterion's
 * average plus an overall score (the mean of the five averages).
 * </p>
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.rating.RatingController} &ndash; REST endpoints under
 *       {@code /rooms/{roomName}/ratings}: read the aggregate, upsert, and remove
 *       the caller's own rating</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.rating.RatingEntity} &ndash; JPA entity for the
 *       {@code room_ratings} table</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.rating.RatingRepository} &ndash; Spring Data
 *       repository for rating persistence and aggregation lookups</li>
 * </ul>
 */
package ch.zhaw.it.pm3.occupi.rating;