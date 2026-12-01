package ch.zhaw.it.pm3.occupi.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when a date query parameter cannot be parsed as an ISO local date.
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidDateParameterException extends RuntimeException {

    public InvalidDateParameterException(String message) {
        super(message);
    }
}
