package vrscb.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Reads and writes the user's local garden snapshot as JSON. */
public final class SaveManager {
    private static final Path FILE = Path.of(System.getProperty("user.home"), ".raisedbed", "save.json");
    private static final Path TEMP_FILE = FILE.resolveSibling("save.json.tmp");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private SaveManager() {
    }

    public static void save(GameState state) throws IOException {
        state.validate();
        Files.createDirectories(FILE.getParent());
        Files.writeString(TEMP_FILE, GSON.toJson(state), StandardCharsets.UTF_8);
        try {
            Files.move(TEMP_FILE, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(TEMP_FILE, FILE, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Returns null when no save exists; malformed saves are reported to the caller. */
    public static GameState load() throws IOException {
        if (!Files.exists(FILE)) return null;
        try {
            GameState state = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), GameState.class);
            if (state == null) throw new IOException("The save file is empty.");
            state.validate();
            return state;
        } catch (JsonParseException | IllegalArgumentException | IllegalStateException ex) {
            throw new IOException("The save file is invalid: " + ex.getMessage(), ex);
        }
    }
}
