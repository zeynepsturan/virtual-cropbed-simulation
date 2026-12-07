package vrscb.model;

/** Pest type: Caterpillar. Targets are defined in {@link PestType}. */
public class Caterpillar extends Pest {
    @Override
    public PestType getType() {
        return PestType.CATERPILLAR;
    }
}
