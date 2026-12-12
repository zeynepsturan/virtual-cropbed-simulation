package vrscb.model;

import java.util.ArrayList;
import java.util.List;

/**
 * The virtual clock of the simulation (FR-35 to FR-41, Figure 3-5). It counts simulated days
 * from day 0 and is the Subject that notifies the time observers (Observer pattern, NFR-15).
 *
 * Every new day, in this order (FR-40, Figure 3-15):
 * 1. day + 1,
 * 2. the WeatherManager generates the weather of the day and notifies the weather observers,
 * 3. every registered TimeObserver receives dayPassed(day), in registration order.
 *
 * Registration order matters: a SoilModule must be registered before the plants of its bed,
 * because plants read the soil moisture of the same day (see {@link Plant}). The RaisedBed
 * registers its SoilModule when the bed is created, so this holds automatically.
 *
 * The clock depends only on the TimeObserver interface and the WeatherManager, never on Plant
 * or SoilModule, so new objects can subscribe without changing this class (SC-6).
 *
 * <h2>Real time</h2>
 * The clock has no thread or timer of its own, so the model does not depend on JavaFX and can be
 * tested without a GUI. The GUI calls {@link #update(double)} regularly with the real time that
 * has passed, for example from a javafx.animation.AnimationTimer:
 * <pre>
 *   new AnimationTimer() {
 *       private long last = 0;
 *       public void handle(long now) {
 *           if (last != 0 &amp;&amp; clock.update((now - last) / 1e9)) {
 *               refreshView();                    // a new day has started
 *           }
 *           last = now;
 *       }
 *   }.start();
 * </pre>
 * Everything then runs on the JavaFX thread, so the GUI can read plants and soil safely.
 */
public class SimulationClock {

    private final WeatherManager weatherManager;
    private final List<TimeObserver> observers = new ArrayList<>();

    private int day = 0;
    private SimulationState state = SimulationState.PAUSED;
    private SimulationSpeed speed = SimulationSpeed.X1;

    /** Real seconds the day in progress takes; fixed when the day starts (FR-37). */
    private double currentDayLength;
    /** Real seconds of RUNNING time since the day in progress started. */
    private double elapsedInCurrentDay = 0.0;

    /**
     * Creates the clock at day 0 in the PAUSED state with speed 1x (FR-1, Figure 3-5).
     *
     * @param weatherManager generates the weather at the start of every day (FR-40)
     */
    public SimulationClock(WeatherManager weatherManager) {
        if (weatherManager == null) {
            throw new IllegalArgumentException("weatherManager must not be null");
        }
        this.weatherManager = weatherManager;
        this.currentDayLength = speed.getSecondsPerDay();
    }

    // ------------------------------------------------------------------
    // Observer registration
    // ------------------------------------------------------------------

    /**
     * Registers an observer. Observers are notified in the order they were registered.
     * Returns false (and changes nothing) if the observer is null or already registered.
     */
    public boolean register(TimeObserver observer) {
        if (observer == null || observers.contains(observer)) {
            return false;
        }
        observers.add(observer);
        return true;
    }

    /** Removes an observer (for example a removed plant or bed). Returns false if it was not registered. */
    public boolean unregister(TimeObserver observer) {
        return observers.remove(observer);
    }

    public int getObserverCount() {
        return observers.size();
    }

    // ------------------------------------------------------------------
    // Pause, resume, speed (UC-14, UC-18)
    // ------------------------------------------------------------------

    /** FR-38: days stop passing automatically. Does nothing if already PAUSED. */
    public void pause() {
        state = SimulationState.PAUSED;
    }

    /** FR-38: days pass automatically again. The part of the day already run is kept. */
    public void resume() {
        state = SimulationState.RUNNING;
    }

    /**
     * FR-37: selects the speed. The day in progress keeps its length; the new speed is used
     * from the next day on. The state (RUNNING / PAUSED) does not change (Figure 3-5).
     */
    public void setSpeed(SimulationSpeed speed) {
        if (speed == null) {
            throw new IllegalArgumentException("speed must not be null");
        }
        this.speed = speed;
    }

    // ------------------------------------------------------------------
    // Time progression (UC-13)
    // ------------------------------------------------------------------

    /**
     * FR-36: called by the GUI with the real time that has passed since its last call.
     * While RUNNING, a new day starts when the real-time interval of the day has passed.
     * While PAUSED, or for a negative or invalid value, nothing happens.
     *
     * At most one day passes per call. If the GUI was blocked for a long time (for example the
     * computer was asleep), the rest of that time is dropped, so no burst of days follows.
     *
     * @param elapsedSeconds real seconds since the last call
     * @return true if a new day has started (the GUI should refresh)
     */
    public boolean update(double elapsedSeconds) {
        if (state != SimulationState.RUNNING || !(elapsedSeconds > 0.0) || !Double.isFinite(elapsedSeconds)) {
            return false;
        }
        elapsedInCurrentDay += elapsedSeconds;
        if (elapsedInCurrentDay < currentDayLength) {
            return false;
        }
        double leftover = elapsedInCurrentDay - currentDayLength;
        nextDay();
        elapsedInCurrentDay = leftover < currentDayLength ? leftover : 0.0;
        return true;
    }

    /**
     * FR-39: the Gardener advances the clock by exactly one day. Only allowed while PAUSED
     * (Figure 3-5); while RUNNING a {@link GardenException} is thrown and nothing changes.
     */
    public void advanceOneDay() {
        if (state == SimulationState.RUNNING) {
            throw new GardenException("The simulation is running. Pause it first to advance one day.");
        }
        nextDay();
        elapsedInCurrentDay = 0.0;
    }

    /**
     * FR-41: the clock goes back to day 0 in the PAUSED state. The selected speed and the
     * registered observers are kept; removing the plants, clearing the harvest history and
     * restoring the soil values is done by the Backyard.
     */
    public void reset() {
        day = 0;
        state = SimulationState.PAUSED;
        elapsedInCurrentDay = 0.0;
        currentDayLength = speed.getSecondsPerDay();
    }

    /** FR-40: day + 1, generate the weather, notify the time observers. */
    private void nextDay() {
        day++;
        currentDayLength = speed.getSecondsPerDay();
        weatherManager.generateWeather();
        for (TimeObserver observer : new ArrayList<>(observers)) {
            observer.dayPassed(day);
        }
    }

    // ------------------------------------------------------------------
    // Getters (FR-50: the GUI shows day, state and speed)
    // ------------------------------------------------------------------

    public int getDay() {
        return day;
    }

    public SimulationState getState() {
        return state;
    }

    public boolean isRunning() {
        return state == SimulationState.RUNNING;
    }

    public SimulationSpeed getSpeed() {
        return speed;
    }

    public double getElapsedInCurrentDay() {
        return elapsedInCurrentDay;
    }

    public double getCurrentDayLength() {
        return currentDayLength;
    }

    void restoreState(int day, SimulationSpeed speed, double elapsedInCurrentDay, double currentDayLength) {
        if (day < 0 || speed == null || !Double.isFinite(elapsedInCurrentDay)
                || !Double.isFinite(currentDayLength) || elapsedInCurrentDay < 0
                || currentDayLength <= 0 || elapsedInCurrentDay > currentDayLength) {
            throw new IllegalArgumentException("Invalid saved clock state.");
        }
        this.day = day;
        this.speed = speed;
        this.state = SimulationState.PAUSED;
        this.elapsedInCurrentDay = elapsedInCurrentDay;
        this.currentDayLength = currentDayLength;
    }

    /** The weather of the current day, as generated by the WeatherManager (FR-50). */
    public Weather getCurrentWeather() {
        return weatherManager.getCurrentWeather();
    }

    @Override
    public String toString() {
        return "Day " + day + " " + state + " " + speed.getLabel();
    }
}
