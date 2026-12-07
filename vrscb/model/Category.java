package vrscb.model;

/** The six plant categories (FR-7, Table 3-2). */
public enum Category {
    FRUITING("Fruiting"), LEAFY("Leafy"), ROOT("Root"),
    LEGUME("Legume"), HERB("Herb"), BRASSICA("Brassica");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
