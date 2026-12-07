package angrtea.bas;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BedrockAdvancementScreen implements ClientModInitializer {
	public static final String MOD_ID = "bas";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static KeyMapping showCategoryNames;

	@Override
	public void onInitializeClient() {
		LOGGER.info("Initialize the Bedrock Advancements Screen mod!");

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "category"));

        showCategoryNames = KeyMappingHelper.registerKeyMapping(
                new KeyMapping(
                        "key.bas.show_category_names",
                        InputConstants.Type.KEYBOARD,
                        InputConstants.KEY_LSHIFT,
                        category
                ));
        Config.load();
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
