package vrscb.model;

/** State of the SimulationClock (FR-36, FR-38, FR-39, Figure 3-5). */
public enum SimulationState {

    /** Days pass automatically at the real-time interval of the selected speed (FR-36). */
    RUNNING,

    /** Days do not pass automatically; the Gardener can advance exactly one day (FR-39). */
    PAUSED
}
