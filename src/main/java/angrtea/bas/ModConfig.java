package angrtea.bas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class ModConfig {

    public static class ConfigData {
        public Map<String, Integer> color = new HashMap<>();
        public Map<String, Boolean> other = new HashMap<>();
        public Map<String, Integer> otherInt = new HashMap<>();
    }
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static final Path file = FabricLoader.getInstance().getConfigDir().resolve("bedrockadvancementscreen.json");

    public static void save(Map<String, Integer> color, boolean showCategoryMarks, boolean showCategoryNames, boolean advancementTextDropShadow, boolean showHiddenAdvancements, boolean showAdvancementOpenType, int speedShowAdvancement, boolean preMoveToCategoryInMarks) {
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException e) {
            BedrockAdvancementScreen.LOGGER.error(BedrockAdvancementScreen.MOD_ID + ": Failed to create config dir! {}", String.valueOf(e));
        }

        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                ConfigData data = new ConfigData();
                data.color = color;
                data.other.put("showCategoryMarks", showCategoryMarks);
                data.other.put("showCategoryNames", showCategoryNames);
                data.other.put("advancementTextDropShadow", advancementTextDropShadow);
                data.other.put("showHiddenAdvancements", showHiddenAdvancements);
                data.other.put("showAdvancementOpenType", showAdvancementOpenType);
                data.otherInt.put("speedShowAdvancement", speedShowAdvancement);
                data.other.put("preMoveToCategoryInMarks", preMoveToCategoryInMarks);
                String json = gson.toJson(data);
                writer.write(json);
            } catch (IOException exception) {
                BedrockAdvancementScreen.LOGGER.error(BedrockAdvancementScreen.MOD_ID + ": Can't save config file! {}", String.valueOf(exception));
            }
    }

    public static ConfigData load() {
        if(Files.exists(file)) {
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                ConfigData obj = gson.fromJson(reader, ConfigData.class);

                if(obj == null) obj = new ConfigData();
                if(obj.color == null) obj.color = new HashMap<>();
                if(obj.other == null) obj.other = new HashMap<>();
                if(obj.otherInt == null) obj.otherInt = new HashMap<>();

                return obj;

            } catch (IOException | JsonParseException e) {
                BedrockAdvancementScreen.LOGGER.error(BedrockAdvancementScreen.MOD_ID + ": Failed to load config file! {}", String.valueOf(e));
                return new ConfigData();
            }
        } else {
            return new ConfigData();
        }
    }
}