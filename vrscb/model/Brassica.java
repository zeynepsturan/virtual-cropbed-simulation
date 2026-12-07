package vrscb.model;

/** Category interface: Brassica plants (Table 3-2). */
public interface Brassica extends PlantCategory {
    @Override
    default Category getCategory() {
        return Category.BRASSICA;
    }
}
