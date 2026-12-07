package vrscb.model;

/** The 17 plant species of Table 3-1. Their numbers are in {@link Config}. */
public enum Species {
    TOMATO("Tomato"), PEPPER("Pepper"), CUCUMBER("Cucumber"),
    LETTUCE("Lettuce"), SPINACH("Spinach"), ARUGULA("Arugula"),
    CARROT("Carrot"), RADISH("Radish"), BEET("Beet"),
    BEAN("Bean"), PEA("Pea"),
    BASIL("Basil"), MINT("Mint"), PARSLEY("Parsley"),
    BROCCOLI("Broccoli"), CAULIFLOWER("Cauliflower"), CABBAGE("Cabbage");

    private final String displayName;

    Species(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
