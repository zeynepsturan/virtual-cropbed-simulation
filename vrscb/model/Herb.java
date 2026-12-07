package vrscb.model;

/** Category interface: Herb plants (Table 3-2). */
public interface Herb extends PlantCategory {
    @Override
    default Category getCategory() {
        return Category.HERB;
    }
}
