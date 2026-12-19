package vrscb.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A modular raised bed in the backyard (FR-3 to FR-10, FR-16, FR-41).
 *
 * Composition (Section 3.2.1): the bed creates and owns exactly one SoilModule and holds its
 * plants. Removing the bed removes its soil and its plants together with their pests (FR-6).
 *
 * Observer registration (Figures 3-7 to 3-10): the bed registers its SoilModule and every plant
 * it creates with the SimulationClock and the WeatherManager, and unregisters them when they are
 * removed. The SoilModule is registered when the bed is created, so always before the plants of
 * the bed, and the clock therefore updates the soil moisture before the plants read it.
 *
 * Plants sit in numbered slots 0 .. capacity-1, so the GUI can show each plant at a fixed
 * position. A DEAD plant keeps its slot until the Gardener removes it (FR-16).
 *
 * Beds are created only by the Backyard, see {@link Backyard#addBed(int)}.
 */
public class RaisedBed {

    private final int id;
    private int capacity;
    private final Backyard backyard;
    private final SoilModule soil;
    private final Plant[] slots = new Plant[Config.MAX_BED_CAPACITY];
    private boolean removed = false;

    /**
     * FR-3: creates the bed with the given capacity and exactly one SoilModule with the initial
     * soil values of Table 3-3, and registers the soil as a time and weather observer.
     * An invalid capacity is rejected before anything is created (FR-4, NFR-5).
     *
     * @param backyard the backyard that owns this bed (its clock, weather manager, shared Random,
     *                 plant death notification and harvest history are used)
     */
    RaisedBed(int id, int capacity, Backyard backyard) {
        checkCapacity(capacity);
        this.id = id;
        this.capacity = capacity;
        this.backyard = backyard;
        this.soil = new SoilModule(this::getLivingPlantCount);
        backyard.getClock().register(soil);
        backyard.getWeatherManager().register(soil);
    }

    // ------------------------------------------------------------------
    // Capacity (FR-4, FR-5)
    // ------------------------------------------------------------------

    /**
     * Reads a capacity typed by the Gardener (FR-4, NFR-4). Empty, non-numeric and out-of-range
     * text is rejected with a {@link GardenException} whose message can be shown as it is.
     */
    public static int parseCapacity(String text) {
        String trimmed = text == null ? "" : text.trim();
        int value;
        try {
            value = Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            throw new GardenException(capacityMessage(trimmed.isEmpty() ? null : "\"" + trimmed + "\""));
        }
        checkCapacity(value);
        return value;
    }

    /** FR-4: the capacity must be a whole number between 1 and 10. */
    static void checkCapacity(int capacity) {
        if (capacity < Config.MIN_BED_CAPACITY || capacity > Config.MAX_BED_CAPACITY) {
            throw new GardenException(capacityMessage(String.valueOf(capacity)));
        }
    }

    private static String capacityMessage(String entered) {
        return "Bed capacity must be a whole number between " + Config.MIN_BED_CAPACITY + " and "
                + Config.MAX_BED_CAPACITY + (entered == null ? "." : " (you entered " + entered + ").");
    }

    /**
     * FR-5: changes the capacity. Rejected (and nothing changes) if the new capacity is invalid or
     * smaller than the number of plants in the bed; DEAD plants count, because they still take a
     * place (FR-16). Plants in slots that no longer exist move to the first free slots, in order.
     */
    public void setCapacity(int newCapacity) {
        checkNotRemoved();
        checkCapacity(newCapacity);
        int count = getPlantCount();
        if (newCapacity < count) {
            throw new GardenException(getName() + " has " + count + (count == 1 ? " plant" : " plants")
                    + ", so its capacity cannot be lower than " + count
                    + ". Remove plants first or choose a capacity of at least " + count + ".");
        }
        for (int slot = newCapacity; slot < capacity; slot++) {
            if (slots[slot] != null) {
                slots[firstFreeSlot(newCapacity)] = slots[slot];
                slots[slot] = null;
            }
        }
        capacity = newCapacity;
    }

    // ------------------------------------------------------------------
    // Plants (FR-8 to FR-10)
    // ------------------------------------------------------------------

    /** FR-8, FR-9: adds a new plant of the species in the first free slot. See {@link #addPlant(Species, int)}. */
    public Plant addPlant(Species species) {
        checkNotRemoved();
        checkNotFull();
        return addPlant(species, firstFreeSlot(capacity));
    }

    /**
     * FR-8: creates a plant of the species in the SEED stage with age 0 (initial values come
     * from Plant and Config) in the given slot, and registers it as a time and weather observer.
     *
     * @throws GardenException if the bed is full (FR-9) or the slot is already taken
     * @throws IllegalArgumentException if the species is null or the slot does not exist
     */
    public Plant addPlant(Species species, int slot) {
        checkNotRemoved();
        if (species == null) {
            throw new IllegalArgumentException("species must not be null");
        }
        checkNotFull();
        checkSlot(slot);
        if (slots[slot] != null) {
            throw new GardenException("Slot " + (slot + 1) + " of " + getName()
                    + " is already taken by a " + slots[slot].getName() + ". Choose an empty slot.");
        }
        Plant plant = PlantFactory.create(species, soil, backyard.getRandom(), backyard::plantDied);
        slots[slot] = plant;
        backyard.getClock().register(plant);
        backyard.getWeatherManager().register(plant);
        return plant;
    }

    /**
     * FR-10: removes the plant (also a DEAD plant) with its pests and unregisters it as an
     * observer. Harvest records are kept by the Backyard. Returns false if the plant is not in
     * this bed.
     */
    public boolean removePlant(Plant plant) {
        int slot = getSlotOf(plant);
        if (slot < 0) {
            return false;
        }
        clearSlot(slot);
        return true;
    }

    private void clearSlot(int slot) {
        Plant plant = slots[slot];
        backyard.getClock().unregister(plant);
        backyard.getWeatherManager().unregister(plant);
        slots[slot] = null;                  // its pests belong to the plant and go with it
    }

    private void removeAllPlants() {
        for (int slot = 0; slot < slots.length; slot++) {
            if (slots[slot] != null) {
                clearSlot(slot);
            }
        }
    }

    // ------------------------------------------------------------------
    // Called by the Backyard
    // ------------------------------------------------------------------

    /** FR-6: removes all plants and the soil and unregisters them. The bed cannot be used afterwards. */
    void removeContents() {
        removeAllPlants();
        backyard.getClock().unregister(soil);
        backyard.getWeatherManager().unregister(soil);
        removed = true;
    }

    /** FR-41: removes all plants and restores the initial soil values; the capacity is kept. */
    void reset() {
        removeAllPlants();
        soil.reset();
    }

    // ------------------------------------------------------------------
    // Getters (the GUI and the gardening tools only read)
    // ------------------------------------------------------------------

    public int getId() {
        return id;
    }

    /** For example "Bed 2"; used in the GUI and in messages for the Gardener. */
    public String getName() {
        return "Bed " + id;
    }

    public int getCapacity() {
        return capacity;
    }

    public SoilModule getSoil() {
        return soil;
    }

    /** The backyard this bed belongs to (the HarvestingTool adds harvest records to it). */
    public Backyard getBackyard() {
        return backyard;
    }

    /** All plants of the bed in slot order, including DEAD plants. */
    public List<Plant> getPlants() {
        List<Plant> plants = new ArrayList<>();
        for (int slot = 0; slot < capacity; slot++) {
            if (slots[slot] != null) {
                plants.add(slots[slot]);
            }
        }
        return Collections.unmodifiableList(plants);
    }

    /** The plant in the slot, or null if the slot is empty. */
    public Plant getPlantAt(int slot) {
        checkSlot(slot);
        return slots[slot];
    }

    /** The slot of the plant, or -1 if the plant is not in this bed. */
    public int getSlotOf(Plant plant) {
        if (plant != null) {
            for (int slot = 0; slot < capacity; slot++) {
                if (slots[slot] == plant) {
                    return slot;
                }
            }
        }
        return -1;
    }

    public boolean contains(Plant plant) {
        return getSlotOf(plant) >= 0;
    }

    /** Plants that are not DEAD; they use the soil quality every day. */
    public int getLivingPlantCount() {
        int count = 0;
        for (int slot = 0; slot < capacity; slot++) {
            if (slots[slot] != null && !slots[slot].isDead()) {
                count++;
            }
        }
        return count;
    }

    public int getPlantCount() {
        int count = 0;
        for (int slot = 0; slot < capacity; slot++) {
            if (slots[slot] != null) {
                count++;
            }
        }
        return count;
    }

    public boolean isFull() {
        return getPlantCount() >= capacity;
    }

    public boolean isEmpty() {
        return getPlantCount() == 0;
    }

    /** True if at least one plant of the bed has a pest (FR-27). */
    public boolean hasPests() {
        for (int slot = 0; slot < capacity; slot++) {
            if (slots[slot] != null && slots[slot].hasPests()) {
                return true;
            }
        }
        return false;
    }

    /** True after the bed has been removed from the backyard. */
    public boolean isRemoved() {
        return removed;
    }

    // ------------------------------------------------------------------

    private void checkNotFull() {
        if (isFull()) {
            throw new GardenException(getName() + " is full (" + getPlantCount() + "/" + capacity
                    + "). Remove a plant or choose another bed.");
        }
    }

    private void checkSlot(int slot) {
        if (slot < 0 || slot >= capacity) {
            throw new IllegalArgumentException("Slot " + slot + " does not exist in " + getName()
                    + " (slots 0 to " + (capacity - 1) + ")");
        }
    }

    private void checkNotRemoved() {
        if (removed) {
            throw new GardenException(getName() + " has been removed from the backyard. Choose another bed.");
        }
    }

    /** First empty slot below the limit, or -1 if there is none. */
    private int firstFreeSlot(int limit) {
        for (int slot = 0; slot < limit; slot++) {
            if (slots[slot] == null) {
                return slot;
            }
        }
        return -1;
    }

    @Override
    public String toString() {
        return getName() + " (" + getPlantCount() + "/" + capacity + " plants, " + soil + ")";
    }
}
