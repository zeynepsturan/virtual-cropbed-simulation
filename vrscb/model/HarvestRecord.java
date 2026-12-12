package vrscb.model;

/**
 * The result of one harvest, kept in the backyard's harvest history (FR-46, FR-52).
 *
 * @param plantName      species of the plant, for example "Carrot"
 * @param category       category of the plant
 * @param expectedYieldKg the yield of this harvest for a plant with full health (expected yield
 *                       of the species divided by its number of harvests)
 * @param yieldKg        the actual yield of this harvest: the expected yield times the health
 * @param day            the simulation day of the harvest
 */
public record HarvestRecord(String plantName, Category category, double expectedYieldKg, double yieldKg, int day) { }
