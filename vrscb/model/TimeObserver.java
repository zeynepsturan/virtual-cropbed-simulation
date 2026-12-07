package vrscb.model;

/** Notified by the SimulationClock when a simulated day passes (FR-40). */
public interface TimeObserver {
    void dayPassed(int day);
}
