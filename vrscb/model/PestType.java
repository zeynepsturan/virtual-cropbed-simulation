package vrscb.model;

import java.util.Set;
import java.util.function.Supplier;

/** The three pest types of FR-23 and the categories each one attacks. */
public enum PestType {
    APHID("Aphid", Set.of(Category.FRUITING, Category.LEGUME), Aphid::new),
    CATERPILLAR("Caterpillar", Set.of(Category.BRASSICA, Category.LEAFY), Caterpillar::new),
    ROOT_FLY("RootFly", Set.of(Category.ROOT, Category.HERB), RootFly::new);

    private final String displayName;
    private final Set<Category> targets;
    private final Supplier<Pest> factory;

    PestType(String displayName, Set<Category> targets, Supplier<Pest> factory) {
        this.displayName = displayName;
        this.targets = targets;
        this.factory = factory;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Set<Category> getTargets() {
        return targets;
    }

    public boolean attacks(Category category) {
        return targets.contains(category);
    }

    /** Creates a new pest of this type with the initial severity of Table 3-3. */
    public Pest create() {
        return factory.get();
    }
}
