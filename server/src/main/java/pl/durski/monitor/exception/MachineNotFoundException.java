package pl.durski.monitor.exception;

public class MachineNotFoundException extends RuntimeException {

    public MachineNotFoundException(Long id) {
        super("Machine %d was not found".formatted(id));
    }
}
