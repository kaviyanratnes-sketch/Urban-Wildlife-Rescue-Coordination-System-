package wildliferescue.exception;

/** Parent of all the exceptions in this program, so one catch block can handle any of them. */
public class RescueException extends Exception {

    private static final long serialVersionUID = 1L;

    public RescueException(String message) {
        super(message);
    }
}
