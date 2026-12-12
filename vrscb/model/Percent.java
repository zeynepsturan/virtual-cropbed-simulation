package vrscb.model;

/**
 * NFR-3: values between 0 and 1 (moisture, quality, health, hydration, severity) are shown to
 * the Gardener as whole percentages. Used in tool messages; the GUI can use it too.
 */
public final class Percent {

    private Percent() { }

    /** For example 0.725 -> "73%". */
    public static String of(double value) {
        return Math.round(value * 100) + "%";
    }
}
