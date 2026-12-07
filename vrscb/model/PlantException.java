package vrscb.model;

/**
 * A plant operation was rejected (for example harvesting a plant that is not MATURE).
 * The message is written for the Gardener and can be shown in the GUI as it is.
 * The plant is not changed when this is thrown (NFR-5).
 */
public class PlantException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public PlantException(String message) {
        super(message);
    }
}
