package vrscb.model;

/** Category interface: Root plants (Table 3-2). */
public interface Root extends PlantCategory {
    @Override
    default Category getCategory() {
        return Category.ROOT;
    }
}
