package pl.durski.monitor.exception;

public class InvalidAlertStatusException extends RuntimeException {

    public InvalidAlertStatusException() {
        super("Status can only be changed to ACKNOWLEDGED");
    }
}
