package pl.durski.monitor.exception;

public class AlertRuleNotFoundException extends RuntimeException {

    public AlertRuleNotFoundException(Long id) {
        super("Alert rule %d was not found".formatted(id));
    }
}
