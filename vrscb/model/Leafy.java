package vrscb.model;

/** Category interface: Leafy plants (Table 3-2). */
public interface Leafy extends PlantCategory {
    @Override
    default Category getCategory() {
        return Category.LEAFY;
    }

    @Override
    default double getTemperatureDamage(TemperatureState state) {
        return state == TemperatureState.HEAT_WAVE
                ? Config.HEALTH_LOSS_HEAT_WAVE_LEAFY : PlantCategory.super.getTemperatureDamage(state);
    }
}
