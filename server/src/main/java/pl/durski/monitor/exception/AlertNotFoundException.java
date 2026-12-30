package pl.durski.monitor.exception;

public class AlertNotFoundException extends RuntimeException {

    public AlertNotFoundException(Long id) {
        super("Alert %d was not found".formatted(id));
    }
}
