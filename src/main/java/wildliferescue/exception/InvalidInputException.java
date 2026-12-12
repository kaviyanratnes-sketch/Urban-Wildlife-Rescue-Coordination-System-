package wildliferescue.exception;

/** Thrown when input or data is not valid. */
public class InvalidInputException extends RescueException {

    private static final long serialVersionUID = 1L;

    public InvalidInputException(String message) {
        super(message);
    }
}
