package wildliferescue.exception;

/** Thrown when an incident or team does not exist. */
public class NotFoundException extends RescueException {

    private static final long serialVersionUID = 1L;

    public NotFoundException(String message) {
        super(message);
    }
}
