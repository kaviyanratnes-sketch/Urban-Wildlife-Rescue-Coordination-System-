package wildliferescue.exception;

/** Thrown when a team cannot take more work. */
public class TeamUnavailableException extends RescueException {

    private static final long serialVersionUID = 1L;

    public TeamUnavailableException(String message) {
        super(message);
    }
}
