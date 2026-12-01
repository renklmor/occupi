/**
 * Favourite-room feature for authenticated users.
 * <p>
 * Allows users to mark rooms as favourites and retrieve their personal list.
 * Each favourite is stored as a row in the {@code user_favorites} table,
 * keyed by user email and room ID.
 * </p>
 *
 * <ul>
 *   <li>{@link ch.zhaw.it.pm3.occupi.favorite.FavoriteController} – REST endpoints under
 *       {@code /api/favorites}: list, add, and remove favourites for the authenticated user</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.favorite.UserFavoriteEntity} – JPA entity for the
 *       {@code user_favorites} table</li>
 *   <li>{@link ch.zhaw.it.pm3.occupi.favorite.UserFavoriteRepository} – Spring Data
 *       repository for favourite persistence</li>
 * </ul>
 */
package ch.zhaw.it.pm3.occupi.favorite;
