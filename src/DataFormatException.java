/**
 * Thrown when a value or a CSV line is invalid.
 */
public class DataFormatException extends Exception {

    /**
     * Creates the exception with a friendly message.
     *
     * @param message what went wrong
     */
    public DataFormatException(String message) {
        super(message); // pass the message up to Exception
    }
}
