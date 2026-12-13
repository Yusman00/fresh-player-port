package local.freshplayer;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Ordered assignments matter: the original pack uses previous-frame variables. */
public final class AnimationProgram {
    public static final String PACK = "FA+Player-v1.1.zip";
    public static final String INSTALL = "Place " + PACK + " in resourcepacks and restart Minecraft.";
    private static final String CEM = "assets/minecraft/emf/cem/";
    private static final List<String> FILES = List.of("a_player_variables.jpm", "a_player_idle.jpm",
            "a_player_equipment.jpm", "a_player_movement.jpm", "a_player_firstperson.jpm",
            "player.jem", "player_cape.jem", "elytra.jem");
    private final Map<String, Integer> symbols = new LinkedHashMap<>();
    private final List<Assignment> assignments = new ArrayList<>();
    private record Assignment(int target, Expression.Node expression) { }

    private AnimationProgram() {}

    /** Compile the user's local pack once, in evaluation order, without extracting any files. */
    public static AnimationProgram load(Path pack) throws IOException {
        AnimationProgram program = new AnimationProgram();
        try (ZipFile zip = new ZipFile(pack.toFile())) {
            for (String file : FILES) {
                ZipEntry entry = zip.getEntry(CEM + file);
                if (entry == null || entry.getSize() > 1024 * 1024) throw new IOException("Invalid or missing " + file);
                try (Reader reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8)) {
                    JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                    if (file.endsWith(".jpm")) {
                        program.addGroups(root);
                    } else {
                        for (JsonElement model : root.getAsJsonArray("models")) program.addGroups(model.getAsJsonObject());
                    }
                } catch (RuntimeException e) {
                    throw new IOException("Cannot read animation data from " + file, e);
                }
            }
        }
        if (program.assignmentCount() != 558) throw new IOException("Expected Player Extension v1.1 with 558 assignments");
        return program;
    }

    private void addGroups(JsonObject model) {
        if (!model.has("animations")) return;
        for (JsonElement group : model.getAsJsonArray("animations")) {
            for (var pair : group.getAsJsonObject().entrySet()) {
                int target = index(pair.getKey());
                assignments.add(new Assignment(target, Expression.compile(pair.getValue().getAsString(), this::index)));
            }
        }
    }

    private int index(String name) { return symbols.computeIfAbsent(name, key -> symbols.size()); }
    public double[] createState() { return new double[symbols.size()]; }
    public Set<String> symbols() { return Collections.unmodifiableSet(symbols.keySet()); }
    public void set(double[] state, String name, double value) {
        Integer index = symbols.get(name);
        if (index != null) state[index] = Double.isFinite(value) ? value : 0;
    }
    public double get(double[] state, String name) {
        Integer index = symbols.get(name);
        return index == null ? 0 : state[index];
    }
    public void evaluate(double[] state) {
        for (Assignment assignment : assignments) {
            double result = assignment.expression.get(state);
            state[assignment.target] = Double.isFinite(result) ? result : 0;
        }
    }
    public void evaluateStrict(double[] state) {
        for (Assignment assignment : assignments) {
            double result = assignment.expression.get(state);
            if (!Double.isFinite(result)) throw new ArithmeticException("Non-finite animation assignment to index " + assignment.target);
            state[assignment.target] = result;
        }
    }
    public int assignmentCount() { return assignments.size(); }
}
