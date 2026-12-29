package vrscb.model;

/**
 * The simulation speeds the Gardener can select (FR-37) and the real time one simulated day
 * takes at each speed (Table 3-3: 4 s / 2 s / 1 s / 0.5 s at 1x / 2x / 4x / 8x).
 */
public enum SimulationSpeed {
    X1("1x", Config.SECONDS_PER_DAY_1X),
    X2("2x", Config.SECONDS_PER_DAY_2X),
    X4("4x", Config.SECONDS_PER_DAY_4X),
    X8("8x", Config.SECONDS_PER_DAY_8X);

    private final String label;
    private final double secondsPerDay;

    SimulationSpeed(String label, double secondsPerDay) {
        this.label = label;
        this.secondsPerDay = secondsPerDay;
    }

    /** Text for the GUI, for example "2x". */
    public String getLabel() {
        return label;
    }

    /** Real seconds that one simulated day takes at this speed. */
    public double getSecondsPerDay() {
        return secondsPerDay;
    }
}
