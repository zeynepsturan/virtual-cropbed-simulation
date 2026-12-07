package vrscb.model;

/**
 * What a plant needs to know about the soil of its bed. Person B's SoilModule
 * implements this interface. Both values are in the range 0..1.
 */
public interface SoilReader {
    double getMoisture();
    double getQuality();
}
