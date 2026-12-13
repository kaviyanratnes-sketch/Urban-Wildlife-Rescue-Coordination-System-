package wildliferescue.service;

import wildliferescue.exception.InvalidInputException;

/** Checks the coordinator's 4-digit PIN. The PIN is only a simple guard, not real security. */
public class AccessControl {

    public static final String DEFAULT_PIN = "1234";
    public static final int MAX_ATTEMPTS = 3;

    private final String coordinatorPin;

    public AccessControl() {
        this.coordinatorPin = DEFAULT_PIN;
    }

    public AccessControl(String pin) throws InvalidInputException {
        checkFormat(pin);
        this.coordinatorPin = pin;
    }

    /** A PIN must be exactly four digits. */
    public static void checkFormat(String pin) throws InvalidInputException {
        if (pin == null || !pin.matches("[0-9]{4}")) {
            throw new InvalidInputException("The PIN must be exactly 4 digits");
        }
    }

    public boolean isCorrect(String pin) {
        return coordinatorPin.equals(pin);
    }
}
