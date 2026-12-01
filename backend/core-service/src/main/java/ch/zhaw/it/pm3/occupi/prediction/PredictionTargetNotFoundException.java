package ch.zhaw.it.pm3.occupi.prediction;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Raised when a prediction target building or room does not exist.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class PredictionTargetNotFoundException extends RuntimeException {

    /**
     * Creates a not-found exception for an invalid prediction target.
     *
     * @param message detail message describing the missing resource
     */
    public PredictionTargetNotFoundException(String message) {
        super(message);
    }
}
