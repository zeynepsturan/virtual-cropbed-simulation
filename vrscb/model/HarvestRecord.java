package vrscb.model;

/** The result of one harvest, kept in the backyard's harvest history (FR-46). */
public record HarvestRecord(String plantName, Category category, double yieldKg, int day) { }
