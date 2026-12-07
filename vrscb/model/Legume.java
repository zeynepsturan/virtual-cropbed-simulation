package vrscb.model;

/** Category interface: Legume plants (Table 3-2). */
public interface Legume extends PlantCategory {
    @Override
    default Category getCategory() {
        return Category.LEGUME;
    }
}
