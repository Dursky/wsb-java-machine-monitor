package pl.durski.monitor.exception;

public class InvalidTimeRangeException extends RuntimeException {

    public InvalidTimeRangeException() {
        super("Parameter 'from' must be earlier than 'to'");
    }
}
