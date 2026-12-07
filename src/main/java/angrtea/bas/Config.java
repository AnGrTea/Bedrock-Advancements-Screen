package angrtea.bas;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;

public class Config implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> open(AdvancementsScreen.getAdvancementHolderMap(), parent, false);
    }

    public static Map<String, Integer> tabColors = new HashMap<>();
    public static boolean showCategoryMarks = true;
    public static boolean showCategoryNames = true;
    public static boolean advancementTextDropShadow = false;
    public static boolean showHiddenAdvancements = false;
    public static boolean showAdvancementOpenType = true;
    public static int speedShowAdvancement = 500;
    public static boolean preMoveToCategoryInMarks = false;

    public static void load() {
        ModConfig.ConfigData data = ModConfig.load();
        showCategoryMarks = data.other.getOrDefault("showCategoryMarks", true);
        showCategoryNames = data.other.getOrDefault("showCategoryNames", true);
        advancementTextDropShadow = data.other.getOrDefault("advancementTextDropShadow", false);
        showHiddenAdvancements = data.other.getOrDefault("showHiddenAdvancements", false);
        showAdvancementOpenType = data.other.getOrDefault("showAdvancementOpenType", true);
        speedShowAdvancement = data.otherInt.getOrDefault("speedShowAdvancement", 500);
        preMoveToCategoryInMarks = data.other.getOrDefault("preMoveToCategoryInMarks", false);
        if(data.color != null) {
            tabColors = data.color;
        }
    }

    public static Screen open(Map<AdvancementTab, AdvancementsScreen.TabData> map, Screen screen_, boolean fromGame) {
        load();

        ConfigBuilder builder = ConfigBuilder.create().setTitle(Component.translatable("title.bas.config")).setParentScreen(screen_);
        ConfigCategory general = builder.getOrCreateCategory(Component.translatable("category.bas.general"));
        ConfigEntryBuilder entryBuilder = builder.entryBuilder();
        SubCategoryBuilder colors = entryBuilder.startSubCategory(Component.translatable(fromGame ? "subcategory.bas.colors" : "subcategory.bas.colors_alt")).setExpanded(true);
        SubCategoryBuilder other = entryBuilder.startSubCategory(Component.translatable("subcategory.bas.other")).setExpanded(true);

            for (Map.Entry<AdvancementTab, AdvancementsScreen.TabData> tabDataMap : map.entrySet()) {
                String str = tabDataMap.getKey().getRootAdvancement().id().toString();

                int color = tabColors.getOrDefault(str, tabDataMap.getValue().color()) & 0xFFFFFF;

                colors.add(entryBuilder.startColorField(tabDataMap.getValue().title(), color)
                        .setDefaultValue(0xFFFFFF)
                        .setSaveConsumer(newValue -> tabColors.put(str, 0xFF000000 | newValue)).build());
            }

        other.add(entryBuilder.startBooleanToggle(Component.translatable("subcategory.bas.showCategoryMarks"), showCategoryMarks)
                .setDefaultValue(true)
                .setSaveConsumer(newValue -> showCategoryMarks = newValue)
                .build());
        other.add(entryBuilder.startBooleanToggle(Component.translatable("subcategory.bas.showCategoryNames", BedrockAdvancementScreen.showCategoryNames.getTranslatedKeyMessage()), showCategoryNames)
                .setDefaultValue(true)
                .setSaveConsumer(newValue -> showCategoryNames = newValue)
                .build());
        other.add(entryBuilder.startBooleanToggle(Component.translatable("subcategory.bas.advancementTextDropShadow", advancementTextDropShadow), advancementTextDropShadow)
                .setDefaultValue(false)
                .setSaveConsumer(newValue -> advancementTextDropShadow = newValue)
                .build());
        other.add(entryBuilder.startBooleanToggle(Component.translatable("subcategory.bas.showHiddenAdvancements.title", showHiddenAdvancements), showHiddenAdvancements)
                .setDefaultValue(false)
                .setSaveConsumer(newValue -> showHiddenAdvancements = newValue)
                        .setTooltip(Component.translatable("subcategory.bas.showHiddenAdvancements.description"))
                .build());
        other.add(entryBuilder.startBooleanToggle(Component.translatable("subcategory.bas.preMoveToCategoryInMarks.title", preMoveToCategoryInMarks), preMoveToCategoryInMarks)
                .setDefaultValue(false)
                .setSaveConsumer(newValue -> preMoveToCategoryInMarks = newValue)
                .build());

        OpenTypeEnum typeEnum = showAdvancementOpenType ? OpenTypeEnum.STANDARD : OpenTypeEnum.WITH_OFFSET;
        other.add(entryBuilder.startEnumSelector(Component.translatable("subcategory.bas.showAdvancementOpenType.title"), OpenTypeEnum.class, typeEnum)
                        .setEnumNameProvider(value -> Component.translatable("subcategory.bas.showAdvancementOpenType.enum." + value.name().toLowerCase()))
                .setDefaultValue(OpenTypeEnum.STANDARD)
                .setSaveConsumer(newValue -> showAdvancementOpenType = newValue.equals(OpenTypeEnum.STANDARD))
                .build());

        other.add(entryBuilder.startIntField(Component.translatable("subcategory.bas.speedShowAdvancement.title", speedShowAdvancement), speedShowAdvancement)
                .setDefaultValue(500)
                .setSaveConsumer(newValue -> speedShowAdvancement = newValue)
                .setMin(1)
                .build());

        general.addEntry(colors.build());
        general.addEntry(other.build());

            builder.setSavingRunnable(() -> ModConfig.save(tabColors, showCategoryMarks, showCategoryNames, advancementTextDropShadow, showHiddenAdvancements, showAdvancementOpenType, speedShowAdvancement, preMoveToCategoryInMarks));

            Screen screen = builder.build();
            Minecraft.getInstance().setScreenAndShow(screen);
            return screen;
    }

    private enum OpenTypeEnum {
        STANDARD, WITH_OFFSET
    }
}
