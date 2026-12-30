package pl.durski.monitor.exception;

public class MachineNameUsedException extends RuntimeException {

    public MachineNameUsedException() {
        super("Machine name is already used");
    }
}
