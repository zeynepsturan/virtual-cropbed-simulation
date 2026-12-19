package vrscb.model;

/**
 * Temperature state of a day (FR-32). HEAT_WAVE and COLD_SNAP harm only some categories;
 * EXTREME_HEAT and FROST are dangerous for every plant.
 */
public enum TemperatureState {
    NORMAL, HEAT_WAVE, COLD_SNAP, EXTREME_HEAT, FROST
}
