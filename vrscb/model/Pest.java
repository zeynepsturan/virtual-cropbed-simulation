package vrscb.model;

import java.util.Set;

/**
 * A pest attached to a plant (FR-23 to FR-27). The severity is between 0 and 1.
 * The three pest types (Aphid, Caterpillar, RootFly) only differ in the categories they attack.
 */
public abstract class Pest {

    private double severity = Config.PEST_INITIAL_SEVERITY;

    protected Pest() { }

    public abstract PestType getType();

    /** The categories this pest can attach to. */
    public Set<Category> getTargets() {
        return getType().getTargets();
    }

    public boolean attacks(Category category) {
        return getType().attacks(category);
    }

    public double getSeverity() {
        return severity;
    }

    void restoreSeverity(double severity) {
        if (!Double.isFinite(severity) || severity < 0 || severity > 1) {
            throw new IllegalArgumentException("Invalid saved pest severity.");
        }
        this.severity = severity;
    }

    /** Daily growth of the severity (FR-25). */
    public void grow() {
        severity = Math.min(1.0, severity + Config.PEST_DAILY_GROWTH);
    }

    /** Treatment (FR-26): the severity goes down by the given amount, not below 0. */
    public void reduce(double amount) {
        severity = Math.max(0.0, severity - amount);
    }

    public boolean isGone() {
        return severity <= 1e-9;
    }

    @Override
    public String toString() {
        return getType().getDisplayName() + String.format(" (severity %.2f)", severity);
    }
}
