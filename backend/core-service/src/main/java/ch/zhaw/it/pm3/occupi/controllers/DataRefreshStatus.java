package ch.zhaw.it.pm3.occupi.controllers;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;

/**
 * Immutable snapshot of the most recent data refresh state.
 *
 * @param lastRefreshAttempt    timestamp of the latest refresh attempt
 * @param lastSuccessfulRefresh timestamp of the latest successful refresh
 * @param offline               whether one or more data sources are currently unreachable
 * @param stale                 whether the last successful refresh is older than the allowed max age
 * @param lastErrorSummary      a short summary of the latest refresh error
 */
public record DataRefreshStatus(
        LocalDateTime lastRefreshAttempt,
        LocalDateTime lastSuccessfulRefresh,
        boolean offline,
        boolean stale,
        String lastErrorSummary
) {
    /**
     * Creates the initial status before the first refresh has completed.
     *
     * @return an initial refresh status snapshot
     */
    public static DataRefreshStatus initial() {
        return new DataRefreshStatus(null, null, false, false, null);
    }

    /**
     * Indicates whether a refresh attempt has happened already.
     *
     * @return true if at least one refresh attempt has been made
     */
    @JsonIgnore
    public boolean hasRefreshAttempt() {
        return lastRefreshAttempt != null;
    }

    /**
     * Indicates whether a successful refresh has happened already.
     *
     * @return true if at least one refresh succeeded
     */
    @JsonIgnore
    public boolean hasSuccessfulRefresh() {
        return lastSuccessfulRefresh != null;
    }
}
