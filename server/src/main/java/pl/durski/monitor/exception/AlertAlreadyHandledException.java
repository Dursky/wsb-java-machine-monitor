package pl.durski.monitor.exception;

public class AlertAlreadyHandledException extends RuntimeException {

    public AlertAlreadyHandledException() {
        super("Only an open alert can be acknowledged");
    }
}
