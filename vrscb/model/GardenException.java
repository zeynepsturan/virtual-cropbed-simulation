package vrscb.model;

/**
 * An operation requested by the Gardener was rejected (FR-53), for example advancing one day
 * while the simulation is running. The message is written for the Gardener: it states the
 * reason and what to do instead (NFR-2), and can be shown in the GUI as it is.
 * Nothing is changed when this is thrown (NFR-5).
 *
 * Used by the simulation and garden classes (clock, beds, backyard, tools).
 * Plant operations use {@link PlantException}.
 */
public class GardenException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public GardenException(String message) {
        super(message);
    }

    /** Same message, keeping the original exception (for example a PlantException) as the cause. */
    public GardenException(String message, Throwable cause) {
        super(message, cause);
    }
}
