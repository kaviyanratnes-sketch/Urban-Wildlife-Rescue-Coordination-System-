package wildliferescue.exception;

/** Thrown when a file cannot be read or written. */
public class FileHandlingException extends RescueException {

    private static final long serialVersionUID = 1L;

    public FileHandlingException(String message) {
        super(message);
    }
}
