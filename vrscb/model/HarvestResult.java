package vrscb.model;

/**
 * What Plant.harvest() returns: the record for the harvest history, and whether the
 * plant has to be removed from the bed now (single harvest or last harvest, FR-47).
 */
public record HarvestResult(HarvestRecord record, boolean removable) { }
