package vrscb.model;

/** Pest type: Aphid. Targets are defined in {@link PestType}. */
public class Aphid extends Pest {
    @Override
    public PestType getType() {
        return PestType.APHID;
    }
}
