package vrscb.model;

/** Category interface: Fruiting plants (Table 3-2). */
public interface Fruiting extends PlantCategory {
    @Override
    default Category getCategory() {
        return Category.FRUITING;
    }

    @Override
    default double getTemperatureDamage(TemperatureState state) {
        return state == TemperatureState.COLD_SNAP
                ? Config.HEALTH_LOSS_COLD_SNAP_FRUITING : PlantCategory.super.getTemperatureDamage(state);
    }
}
