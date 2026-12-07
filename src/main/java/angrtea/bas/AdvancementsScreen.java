package angrtea.bas;

import net.minecraft.advancements.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.stats.Stats;
import net.minecraft.stats.StatsCounter;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.List;

public class AdvancementsScreen extends Screen implements ClientAdvancements.Listener {

    public record TabData(Map<AdvancementHolder, AdvancementProgress> map, int color, int height, Component title) {}

    private static final int SPACE = 4;
    private static final int HALF_SPACE = SPACE / 2;
    private static final int TWO_SPACE = SPACE * 2;
    private static final int THREE_SPACE = SPACE * 3;
    private static final int FOUR_SPACE = SPACE * 4;
    private static final int IN_CATEGORY_OFFSET = -1;

    private static final int LEFT_POS_INFO = 10;
    private static final int TOP_POS_INFO = 28;
    private static final int INFO_WIDTH = 112;
    private static final int INFO_TEXT_COMPLETED_OFFSET_X = LEFT_POS_INFO + INFO_WIDTH / 2;
    private static final int INFO_TEXT_COMPLETED_OFFSET_Y = 36;
    private static final int INFO_TEXT_OFFSET_X = LEFT_POS_INFO + INFO_WIDTH / 4;
    private static final int INFO_MAIN_TAB_HEIGHT = 50;
    private static final int INFO_MINOR_TAB_HEIGHT = 24;
    private static final int INFO_MINOR_TAB_OFFSET = 1;

    private static final int BUTTONS_SIZE = 22;
    private static final int SLIDER_LINE_WIDTH = 6;
    private static final int SLIDER_LINE_HEIGHT = 238;
    private static final int SLIDER_WIDTH = 6;
    private static final int SLIDER_HEIGHT = 12;
    private static final int CATEGORY_MARK_WIDTH = 24;
    private static final int CATEGORY_MARK_HEIGHT = 5;

    private static final int TAB_HEAD_WIDTH = 328;
    private static final int TAB_HEAD_HEIGHT = 16;
    private static final int TAB_HEAD_TEXT_BOX_WIDTH = 48;

    private static final int ADVANCEMENT_WIDTH = 328;
    private static final int ADVANCEMENT_HEIGHT = 36;
    private static final int ADVANCEMENT_SPRITE_HEIGHT = 39;
    private static final int ADVANCEMENT_OFFSET_Y = TOP_POS_INFO + BUTTONS_SIZE + TWO_SPACE + TAB_HEAD_HEIGHT + IN_CATEGORY_OFFSET;

    private static final int ADVANCEMENT_ICON_WIDTH = 44;
    private static final int ADVANCEMENT_ICON_HEIGHT = 26;
    private static final int ADVANCEMENT_ICON_OFFSET = 5;

    private static final int ADVANCEMENT_TEXT_OFFSET_X = TWO_SPACE + ADVANCEMENT_ICON_WIDTH;
    private static final int LEFT_POS_ADVANCEMENTS_PART = LEFT_POS_INFO + INFO_WIDTH + SPACE;
    private static final int ADVANCEMENT_PROGRESS_WIDTH = 250;
    private static final int ADVANCEMENT_PROGRESS_OFFSET = 28;

    private static final int SCROLL_SPEED = 16;

    private static final int PROGRESS_TAB_COLOR = 0xFF8CB3FF;

    private static final Identifier TAB_HEAD = BedrockAdvancementScreen.id("textures/gui/advancements/category_head.png");
    private static final Identifier INFO_WINDOW_SPRITE = BedrockAdvancementScreen.id("textures/gui/advancements/info_window.png");
    private static final Identifier BUTTON_ADVANCEMENTS_SORTING = BedrockAdvancementScreen.id("textures/gui/advancements/button_sorting.png");
    private static final Identifier BUTTON_ADVANCEMENTS_FILTER = BedrockAdvancementScreen.id("textures/gui/advancements/button_filter.png");
    private static final Identifier BUTTON_ADVANCEMENTS_SETTINGS = BedrockAdvancementScreen.id("textures/gui/advancements/button_settings.png");
    private static final Identifier BUTTON_ADVANCEMENTS_SETTINGS_HIGHLIGHTED = BedrockAdvancementScreen.id("textures/gui/advancements/button_settings_highlighted.png");

    private static final Identifier ADVANCEMENT_SPRITE = BedrockAdvancementScreen.id("textures/gui/advancements/advancement.png");
    private static final Identifier ADVANCEMENT_SPRITE_HIGHLIGHTED = BedrockAdvancementScreen.id("textures/gui/advancements/advancement_highlighted.png");
    private static final Identifier ADVANCEMENT_WITH_PROGRESS_SPRITE = BedrockAdvancementScreen.id("textures/gui/advancements/advancement_with_progress.png");
    private static final Identifier ADVANCEMENT_WITH_PROGRESS_SPRITE_HIGHLIGHTED = BedrockAdvancementScreen.id("textures/gui/advancements/advancement_with_progress_highlighted.png");
    private static final Identifier ADVANCEMENT_COMPLETED_SPRITE = BedrockAdvancementScreen.id("textures/gui/advancements/advancement_completed_icon.png");

    private static final Identifier ARROW_SPRITE = BedrockAdvancementScreen.id("textures/gui/advancements/arrow.png");

    private static final Identifier SLIDER_SPRITE = BedrockAdvancementScreen.id("textures/gui/advancements/slider.png");
    private static final Identifier SLIDER_LINE_SPRITE = BedrockAdvancementScreen.id("textures/gui/advancements/slider_line.png");
    private static final Identifier CATEGORY_MARK = BedrockAdvancementScreen.id("textures/gui/advancements/category_mark.png");

    private static final Identifier GLASS_BOTTLE = Identifier.withDefaultNamespace("textures/item/glass_bottle.png");
    private static final Identifier POTION_OVERLAY = Identifier.withDefaultNamespace("textures/item/potion_overlay.png");

    private static final Component TITLE = Component.translatable("gui.advancements");

    private final ClientAdvancements advancements;
    private final Screen lastScreen;
    private final StatsCounter stats;

    private int scrolledPixels = 0;
    private int maxScroll = 0;
    private int nextCategoryOffset = 0;
    private int advancementCount = 0;
    private int advancementCompleted = 0;
    private int advancementInProgress = 0;
    private int points = 0;
    private int markOffset = 1;
    private Level level;

    private int additionalWidthAdvancements = 0;

    private boolean isScrollingSlider = false;
    private int sliderY = 0;
    private double mouseX = 0;
    private double mouseY = 0;

    private final Map<AdvancementNode, AdvancementTab> tabs;
    private static Map<AdvancementTab, TabData> advancementHolderMap;

    private boolean offsetUpdated = false;
    private boolean pressedCategoryNames = false;
    private long startShowAdvancement = 0;
    private int showAdvancementOffset = 0;
    private Map.Entry<AdvancementHolder, AdvancementProgress> holderOpenedAdvancement;
    private float elapsed = 0;
    private boolean isShowing = true;
    private int showAdvancementOffsetType = 0;

    private boolean showCategoryMarks = true;
    private boolean showCategoryNames = false;
    private boolean advancementTextDropShadow = false;
    private boolean showAdvancementOpenType = true;
    private int speedShowAdvancement = 500;
    private boolean preMoveToCategoryInMarks = false;
    public boolean enableShowAdvancement = true;

    private Map<AdvancementHolder, AdvancementProgress> progressTabAdvancements = new HashMap<>();

    public AdvancementsScreen(final ClientAdvancements advancements, final @Nullable Screen lastScreen) {
        super(TITLE);
        this.advancements = advancements;
        this.lastScreen = lastScreen;
        this.tabs = new LinkedHashMap<>();
        advancementHolderMap = new LinkedHashMap<>();

        Minecraft mc = this.minecraft;
        ClientPacketListener listener = mc.getConnection();
        LocalPlayer player = mc.player;
        if(listener != null && player != null) {
            mc.getConnection().send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
            this.stats = player.getStats();
            this.level = player.level();
            BedrockAdvancementScreen.LOGGER.debug("requested player statistics");
        } else {
            this.stats = null;
        }
    }

    @Override
    protected void init() {
        Config.load();
        this.advancements.setListener(this);
        this.showCategoryMarks = Config.showCategoryMarks;
        this.showCategoryNames = Config.showCategoryNames;
        this.advancementTextDropShadow = Config.advancementTextDropShadow;
        this.showAdvancementOpenType = Config.showAdvancementOpenType;
        this.speedShowAdvancement = Config.speedShowAdvancement;
        this.preMoveToCategoryInMarks = Config.preMoveToCategoryInMarks;
        update();
        super.init();
    }

    @Override
    public void extractBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), 0x18000000);
    }

    @Override
    public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);

        if(!offsetUpdated) {
            widthCalc();
            this.isScrollingSlider = false;
        }

        if(startShowAdvancement != 0) {
            if(this.isShowing) showAdvancement();
            else hideAdvancement();
            if(this.showAdvancementOpenType) {
                this.showAdvancementOffsetType = this.showAdvancementOffset;
                this.showAdvancementOffset = 0;
            }
        }

        maxScroll = Math.max(0, nextCategoryOffset - (this.height / 5 * 4));
        if(maxScroll == 0) {
            scrolledPixels = 0;
            sliderY = TOP_POS_INFO;
        } else {
            this.scrolledPixels = Mth.clamp(this.scrolledPixels, -maxScroll, 0);
        }

        renderInfoWindow(graphics);
        renderButtons(graphics);
        renderTabs(graphics);

        renderSlider(graphics);

        renderAdvancementInfo(graphics);
    }

    private void renderInfoWindow(GuiGraphicsExtractor graphics) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, INFO_WINDOW_SPRITE, LEFT_POS_INFO + this.showAdvancementOffset, TOP_POS_INFO, 0, 0, INFO_WIDTH, 125, 112, 125);

        int x = INFO_TEXT_OFFSET_X + this.showAdvancementOffset;

        if (this.stats != null) {
            if (this.advancementCompleted == this.advancementCount && advancementCompleted != 0) {
                graphics.centeredText(this.font,
                        Component.literal(this.advancementCompleted + " ").append(Component.translatable("advancement.bas.of")).append(" " + this.advancementCount),
                        INFO_TEXT_COMPLETED_OFFSET_X + this.showAdvancementOffset,
                        TOP_POS_INFO + INFO_TEXT_COMPLETED_OFFSET_Y,
                        0xFFFFC763);
            } else graphics.centeredText(this.font,
                    Component.literal(this.advancementCompleted + " ").append(Component.translatable("advancement.bas.of")).append(" " + this.advancementCount),
                    INFO_TEXT_COMPLETED_OFFSET_X + this.showAdvancementOffset,
                    TOP_POS_INFO + INFO_TEXT_COMPLETED_OFFSET_Y,
                    0xFFFFFFFF);

            int y = TOP_POS_INFO + INFO_MAIN_TAB_HEIGHT + 1;
            int nextTabYOffset = INFO_MINOR_TAB_HEIGHT + INFO_MINOR_TAB_OFFSET;
            int textY = INFO_MINOR_TAB_HEIGHT / 9;

            graphics.text(this.font,
                    Component.translatable("advancement.bas.inprogress"),
                    x,
                    y + textY,
                    0xFFB5B5B5
            );

            graphics.text(this.font,
                    Component.literal(advancementInProgress + ""),
                    x,
                    y + textY * 6,
                    0xFFFFFFFF
            );

            y += nextTabYOffset;

            graphics.text(this.font,
                    Component.translatable("advancement.bas.score"),
                    x,
                    y + textY,
                    0xFFB5B5B5
            );

            graphics.text(this.font,
                    Component.literal(this.points + ""),
                    x,
                    y + textY * 6,
                    0xFFFFFFFF
            );

            y += nextTabYOffset;

            graphics.text(this.font,
                    Component.translatable("advancement.bas.tig"),
                    x,
                    y + textY,
                    0xFFB5B5B5
            );
            graphics.text(this.font,
                    Component.translatable("gui.hours", (float) Math.round((float) stats.getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) / 72000 * 100) / 100),
                    x,
                    y + textY * 6,
                    0xFFFFFFFF
            );
        }

        renderPercent(graphics);
    }

    private void renderPercent(GuiGraphicsExtractor graphics) {

        float progress = this.advancementCount == 0 ? 0.0F : Mth.clamp((float) advancementCompleted / advancementCount, 0.0F, 1.0F);
        int color = this.advancementCompleted >= this.advancementCount ? 0xFFFFC763 : 0xFF3F4DF9;
        int round = Math.round(32 * progress);

        if(round > 0.0F) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, POTION_OVERLAY,
                    INFO_WIDTH / 2 - 8 + this.showAdvancementOffset, TOP_POS_INFO + 2 + (32 - round),
                    0, 32 - round,
                    32, round,
                    32, 32,
                    color
            );
        }

        graphics.blit(RenderPipelines.GUI_TEXTURED, GLASS_BOTTLE,
                INFO_WIDTH / 2 - 8 + this.showAdvancementOffset, TOP_POS_INFO + 2,
                0, 0,
                32, 32,
                32, 32
        );
    }

    private void renderButtons(GuiGraphicsExtractor graphics){
        int x = LEFT_POS_ADVANCEMENTS_PART + this.showAdvancementOffset;
        int y = TOP_POS_INFO + scrolledPixels;

        // TODO: working buttons, highlighting

        //graphics.blit(RenderPipelines.GUI_TEXTURED, BUTTON_ADVANCEMENTS_SORTING, x, y, 0, 0, BUTTONS_SIZE, BUTTONS_SIZE, BUTTONS_SIZE, BUTTONS_SIZE);
        //x += BUTTONS_SIZE + SPACE;
        //graphics.blit(RenderPipelines.GUI_TEXTURED, BUTTON_ADVANCEMENTS_FILTER, x, y, 0, 0, BUTTONS_SIZE, BUTTONS_SIZE, BUTTONS_SIZE, BUTTONS_SIZE);
        //x += BUTTONS_SIZE + SPACE;

        if(mouseX > x && mouseX < x + BUTTONS_SIZE &&
                mouseY > y && mouseY < y + BUTTONS_SIZE) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, BUTTON_ADVANCEMENTS_SETTINGS_HIGHLIGHTED, x,
                    y,
                    0, 0, BUTTONS_SIZE, BUTTONS_SIZE, BUTTONS_SIZE, BUTTONS_SIZE);
        } else {
            graphics.blit(RenderPipelines.GUI_TEXTURED, BUTTON_ADVANCEMENTS_SETTINGS, x,
                    y,
                    0, 0, BUTTONS_SIZE, BUTTONS_SIZE, BUTTONS_SIZE, BUTTONS_SIZE);
        }
    }

    private void renderSlider(GuiGraphicsExtractor graphics) {
        if(maxScroll <= 0) return;
        int xSliderLine = this.width - THREE_SPACE - SLIDER_LINE_WIDTH + this.showAdvancementOffset;
        int minSliderY = TOP_POS_INFO;
        int maxSliderLineY = this.height - TOP_POS_INFO * 2;
        int maxSliderY = this.height - TOP_POS_INFO - (SLIDER_HEIGHT + 1);

        int xSliderTab = this.width - THREE_SPACE - SLIDER_LINE_WIDTH + SLIDER_LINE_WIDTH / 2 - 20 + this.showAdvancementOffset;

        int sliderY = Mth.clamp(this.sliderY, minSliderY, maxSliderY);

        graphics.blit(RenderPipelines.GUI_TEXTURED, SLIDER_LINE_SPRITE, xSliderLine,
                minSliderY,
                0, 0, SLIDER_LINE_WIDTH, maxSliderLineY, SLIDER_LINE_WIDTH, SLIDER_LINE_HEIGHT);

        boolean onTabSlider = false;
        if (this.markOffset != 1) {
            this.scrolledPixels = this.markOffset;
            this.markOffset = 1;
        }
        for (TabData data : this.advancementHolderMap.values()) {
            int fakeHeight = Mth.clamp(Mth.floor(minSliderY + (((double) data.height / (double) maxScroll) * (maxSliderY - minSliderY))), minSliderY, maxSliderY);

            if (this.pressedCategoryNames) {
                int width = font.width(data.title);
                graphics.fill(xSliderTab - width,
                        fakeHeight,
                        xSliderLine, fakeHeight + 2, data.color);
                graphics.text(font, data.title, xSliderTab - width, fakeHeight + 2, data.color);
            }

            if (showCategoryMarks) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, CATEGORY_MARK, xSliderTab,
                        fakeHeight,
                        0, 0, CATEGORY_MARK_WIDTH, CATEGORY_MARK_HEIGHT, CATEGORY_MARK_WIDTH, CATEGORY_MARK_HEIGHT, data.color);

                if (!onTabSlider && !this.isScrollingSlider && this.preMoveToCategoryInMarks) {
                    if (this.mouseX > xSliderTab && this.mouseX < xSliderTab + CATEGORY_MARK_WIDTH &&
                            this.mouseY > fakeHeight && this.mouseY < fakeHeight + CATEGORY_MARK_HEIGHT) {
                        this.markOffset = this.scrolledPixels;
                        this.scrolledPixels = -data.height;
                        onTabSlider = true;
                    }
                }
            }
        }


        graphics.blit(RenderPipelines.GUI_TEXTURED, SLIDER_SPRITE, xSliderLine,
                sliderY,
                0, 0, SLIDER_WIDTH, SLIDER_HEIGHT + 1, SLIDER_WIDTH, SLIDER_HEIGHT + 1);
    }

    private void renderTabs(GuiGraphicsExtractor graphics) {
        Map<AdvancementHolder, AdvancementProgress> inProgress = advancements.progress();

        if (!inProgress.isEmpty()) {
            renderInProgressTab(graphics, inProgress);
        }
            for(Map.Entry<AdvancementTab, TabData> tab : this.advancementHolderMap.entrySet()) {
                TabData data = tab.getValue();
                renderTab(graphics, data, tab.getKey().getTitle(), data.color);
            }
    }

    private void renderTab(GuiGraphicsExtractor graphics, TabData data, Component name, int color){
        renderTabAdvancements(graphics, data.map, data.height);
        renderHeadAndText(graphics, data.height, color, name);
    }

    private void renderInProgressTab(GuiGraphicsExtractor graphics, Map<AdvancementHolder, AdvancementProgress> advancements){
        this.advancementInProgress = this.progressTabAdvancements.size();
        if(advancementInProgress == 0) return;
        renderTabAdvancements(graphics, progressTabAdvancements, 0);
        renderHeadAndText(graphics, 0, PROGRESS_TAB_COLOR, Component.translatable("advancement.bas.inprogress"));
    }

    private void renderTabAdvancements(GuiGraphicsExtractor graphics, Map<AdvancementHolder, AdvancementProgress> advancements, int categoryOffset) {
        int advancementCount = advancements.size();
        List<AdvancementHolder> holders = advancements.keySet().stream().toList();

        for (int i = 0; i < advancementCount; i++) {
            AdvancementHolder holder = holders.get(i);
            AdvancementProgress progress = advancements.getOrDefault(holder, new AdvancementProgress());
            Advancement advancement = holder.value();
            int x = LEFT_POS_ADVANCEMENTS_PART + ADVANCEMENT_TEXT_OFFSET_X + 1 + this.showAdvancementOffset;
            int y = categoryOffset + ADVANCEMENT_OFFSET_Y + (ADVANCEMENT_HEIGHT * i) + IN_CATEGORY_OFFSET * i + scrolledPixels;
            int offsetSprite = 34;
            int offsetX = this.additionalWidthAdvancements - offsetSprite;
            int spriteX = LEFT_POS_ADVANCEMENTS_PART + ADVANCEMENT_WIDTH + offsetX - offsetSprite + this.showAdvancementOffset;

            boolean highlighted = mouseX > LEFT_POS_ADVANCEMENTS_PART + this.showAdvancementOffset && mouseX < LEFT_POS_ADVANCEMENTS_PART + ADVANCEMENT_WIDTH + this.additionalWidthAdvancements - offsetSprite + this.showAdvancementOffset && mouseY > y && mouseY < y + ADVANCEMENT_HEIGHT;

            float percent = progress.getPercent();
            boolean hasPercent = progress.getPercent() == 0 || progress.getPercent() == 1;
            int xProgress = (int) ((ADVANCEMENT_PROGRESS_WIDTH + offsetX) * percent);

            int yTitle = y + TWO_SPACE;
            int yDescription = hasPercent ? y + FOUR_SPACE + SPACE + HALF_SPACE - 1 : y + FOUR_SPACE + HALF_SPACE;

            Identifier sprite = hasPercent ? (highlighted ? ADVANCEMENT_SPRITE_HIGHLIGHTED : ADVANCEMENT_SPRITE) : (highlighted ? ADVANCEMENT_WITH_PROGRESS_SPRITE_HIGHLIGHTED : ADVANCEMENT_WITH_PROGRESS_SPRITE);

            int heightWithOffset = this.height + 30;
            int heightWithOffsetOnTop = -40;

            if(yTitle > heightWithOffset ||
                    y > heightWithOffset ||
                    yDescription > heightWithOffset ||
                    y + ADVANCEMENT_PROGRESS_OFFSET > heightWithOffset ||
                    yTitle < heightWithOffsetOnTop ||
                    y < heightWithOffsetOnTop ||
                    yDescription < heightWithOffsetOnTop ||
                    y + ADVANCEMENT_PROGRESS_OFFSET < heightWithOffsetOnTop) continue;

            if(this.additionalWidthAdvancements > 20) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, sprite,
                        LEFT_POS_ADVANCEMENTS_PART + this.showAdvancementOffset,
                        y,
                        0, 0,
                        ADVANCEMENT_WIDTH, ADVANCEMENT_HEIGHT,
                        ADVANCEMENT_WIDTH, ADVANCEMENT_SPRITE_HEIGHT
                );

                int maxOffset = 276;
                    int newAdditionalWidthAdvancements = this.additionalWidthAdvancements;
                    int currentX = LEFT_POS_ADVANCEMENTS_PART + ADVANCEMENT_WIDTH - offsetSprite + this.showAdvancementOffset;
                    while (newAdditionalWidthAdvancements > 0) {
                        int u = ADVANCEMENT_WIDTH - Math.min(newAdditionalWidthAdvancements, maxOffset);
                        int width = ADVANCEMENT_WIDTH - u;

                        graphics.blit(RenderPipelines.GUI_TEXTURED, sprite,
                                currentX,
                                y,
                                u, 0,
                                width, ADVANCEMENT_HEIGHT,
                                ADVANCEMENT_WIDTH, ADVANCEMENT_SPRITE_HEIGHT
                        );

                        currentX += Math.min(newAdditionalWidthAdvancements, maxOffset) - offsetSprite;
                        newAdditionalWidthAdvancements -= Math.min(newAdditionalWidthAdvancements, maxOffset);
                        if(newAdditionalWidthAdvancements > 0) newAdditionalWidthAdvancements += offsetSprite;
                    }
            } else {
                graphics.blit(RenderPipelines.GUI_TEXTURED, sprite,
                        LEFT_POS_ADVANCEMENTS_PART + this.showAdvancementOffset,
                        y,
                        0, 0,
                        ADVANCEMENT_WIDTH + offsetX, ADVANCEMENT_HEIGHT,
                        ADVANCEMENT_WIDTH, ADVANCEMENT_SPRITE_HEIGHT
                );

                graphics.blit(RenderPipelines.GUI_TEXTURED, sprite,
                        spriteX,
                        y,
                        ADVANCEMENT_WIDTH - offsetSprite, 0,
                        offsetSprite, ADVANCEMENT_HEIGHT,
                        ADVANCEMENT_WIDTH, ADVANCEMENT_SPRITE_HEIGHT
                );

            }

            graphics.blit(RenderPipelines.GUI_TEXTURED, sprite,
                    LEFT_POS_ADVANCEMENTS_PART + ADVANCEMENT_TEXT_OFFSET_X + 1 + this.showAdvancementOffset,
                    y + ADVANCEMENT_PROGRESS_OFFSET,
                    53, 36,
                    xProgress,
                    3,
                    ADVANCEMENT_WIDTH, ADVANCEMENT_SPRITE_HEIGHT
            );

            if (advancement.name().isEmpty() || advancement.display().isEmpty()) continue;

            graphics.item(advancement.display().get().icon().create(), LEFT_POS_ADVANCEMENTS_PART + ADVANCEMENT_ICON_OFFSET + ADVANCEMENT_ICON_WIDTH / 2 - 8 + this.showAdvancementOffset, y + ADVANCEMENT_ICON_OFFSET + ADVANCEMENT_ICON_HEIGHT / 2 - 8);

            if(percent == 1.0F) {
                Matrix3x2fStack stack = graphics.pose();

                stack.pushMatrix();

                stack.translate(LEFT_POS_ADVANCEMENTS_PART + ADVANCEMENT_ICON_OFFSET - 1 + this.showAdvancementOffset, y + ADVANCEMENT_ICON_OFFSET);
                stack.scale(0.54F);

                graphics.blit(RenderPipelines.GUI_TEXTURED, ADVANCEMENT_COMPLETED_SPRITE,
                        0,
                        0,
                        0, 0,
                        84, 50,
                        84, 50
                );
                stack.popMatrix();
            }

            int i1 = 260 + offsetX;

            String title = advancement.display().get().title().getString();
            String description = advancement.display().get().description().getString();

            if(font.width(title) > i1) title = font.plainSubstrByWidth(title,i1) + "...";
            if(font.width(description) > i1) description = font.plainSubstrByWidth(description,i1) + "...";

            graphics.text(this.font, title,
                    x,
                    yTitle,
                    0xFFFFFFFF, advancementTextDropShadow);
            graphics.text(this.font, description,
                    x,
                    yDescription,
                    0xFFD0D1D4, advancementTextDropShadow);
        }
    }

    private void renderHeadAndText(GuiGraphicsExtractor graphics, int oldNextCategoryOffset, int color, Component name) {
        int xHead = LEFT_POS_ADVANCEMENTS_PART + this.showAdvancementOffset;
        int yHead = oldNextCategoryOffset + TOP_POS_INFO + TWO_SPACE + BUTTONS_SIZE + this.scrolledPixels;

        if(this.additionalWidthAdvancements > 20) {

            graphics.blit(RenderPipelines.GUI_TEXTURED, TAB_HEAD, xHead,
                    yHead,
                    0, 0, TAB_HEAD_WIDTH, TAB_HEAD_HEIGHT, TAB_HEAD_WIDTH, TAB_HEAD_HEIGHT, color
            );

            int tabLineWidth = 277;
            int additionalWidth = this.additionalWidthAdvancements - 33;
            int currentX = xHead + TAB_HEAD_WIDTH - 1;
            while (additionalWidth > 0) {

                int u = TAB_HEAD_WIDTH - Math.min(additionalWidth, tabLineWidth);
                int width = Math.min(additionalWidth, tabLineWidth);

                graphics.blit(RenderPipelines.GUI_TEXTURED, TAB_HEAD,
                        currentX,
                        yHead,
                        u, 0,
                        width, TAB_HEAD_HEIGHT,
                        TAB_HEAD_WIDTH, TAB_HEAD_HEIGHT,
                        color);

                currentX += Math.min(additionalWidth, tabLineWidth) - 1;
                additionalWidth -= Math.min(additionalWidth, tabLineWidth);
                if(additionalWidth > 0) additionalWidth += 1;
            }
        } else {

            graphics.blit(RenderPipelines.GUI_TEXTURED, TAB_HEAD, xHead,
                    yHead,
                    0, 0,
                    TAB_HEAD_WIDTH + this.additionalWidthAdvancements - 34, TAB_HEAD_HEIGHT,
                    TAB_HEAD_WIDTH, TAB_HEAD_HEIGHT, color
            );

            graphics.blit(RenderPipelines.GUI_TEXTURED, TAB_HEAD, xHead + TAB_HEAD_WIDTH + this.additionalWidthAdvancements - 34 - 1,
                    yHead,
                    TAB_HEAD_WIDTH - 1, 0,
                    1, TAB_HEAD_HEIGHT,
                    TAB_HEAD_WIDTH, TAB_HEAD_HEIGHT, color
            );

        }

        int newAdditionalWidth = font.width(name) - TAB_HEAD_TEXT_BOX_WIDTH + 11;
        if(newAdditionalWidth > 0) {
            int textBoxWidth = 48;
            int maxOffset = 47;

            int currentX = xHead + TAB_HEAD_TEXT_BOX_WIDTH - 1;
            while(newAdditionalWidth > 0) {
                int offsetX = Math.min(newAdditionalWidth, maxOffset);

                graphics.blit(RenderPipelines.GUI_TEXTURED, TAB_HEAD,
                        currentX,
                        yHead,
                        textBoxWidth - offsetX, 0,
                        offsetX, TAB_HEAD_HEIGHT - 3,
                        TAB_HEAD_WIDTH, TAB_HEAD_HEIGHT,
                        color);

                currentX += (offsetX - 1);
                newAdditionalWidth -= offsetX;
            }
            graphics.text(this.font, name,
                    LEFT_POS_ADVANCEMENTS_PART + SPACE + this.showAdvancementOffset,
                    oldNextCategoryOffset + TOP_POS_INFO + TWO_SPACE + BUTTONS_SIZE + SPACE + scrolledPixels,
                    0xFFFFFFFF
            );
        } else if (font.width(name) < TAB_HEAD_TEXT_BOX_WIDTH) {
            graphics.centeredText(this.font, name,
                    LEFT_POS_ADVANCEMENTS_PART + TAB_HEAD_TEXT_BOX_WIDTH / 2 + this.showAdvancementOffset,
                    oldNextCategoryOffset + TOP_POS_INFO + TWO_SPACE + BUTTONS_SIZE + SPACE + scrolledPixels,
                    0xFFFFFFFF
            );
        } else {
            graphics.text(this.font, name,
                    LEFT_POS_ADVANCEMENTS_PART + SPACE + this.showAdvancementOffset,
                    oldNextCategoryOffset + TOP_POS_INFO + TWO_SPACE + BUTTONS_SIZE + SPACE + scrolledPixels,
                    0xFFFFFFFF
            );
        }
    }

    private void renderAdvancementInfo(GuiGraphicsExtractor graphics) {
            int offset = this.showAdvancementOffset + this.showAdvancementOffsetType;
            if(offset != 0) {
                int x = this.width + offset;

                if(this.holderOpenedAdvancement.getKey().value().display().isEmpty()) return;
                graphics.fill(x, 0, x + -offset, this.height, 0x88000000);
                Component title = this.holderOpenedAdvancement.getKey().value().display().get().title();
                int yTextOffset = 0;
                for(FormattedCharSequence line : font.split(title, -offset - 14)) {
                    graphics.centeredText(font, line, x + -offset / 2, this.height / 2 - 10 + yTextOffset, 0xFFFFFFFF);
                    yTextOffset += 9;
                }
                yTextOffset += 9;
                Component description = this.holderOpenedAdvancement.getKey().value().display().get().description();
                for(FormattedCharSequence line : font.split(description, -offset - 14)) {
                    graphics.centeredText(font, line, x + -offset / 2, this.height / 2 - 10 + yTextOffset, 0xFFFFFFFF);
                    yTextOffset += 9;
                }
                yTextOffset += 4;
                Component progressText = this.holderOpenedAdvancement.getValue().getProgressText();
                if(progressText != null) {
                    graphics.centeredText(font, progressText, x + -offset / 2, this.height / 2 - 10 + yTextOffset, 0xFFFFFFFF);
                }

                Matrix3x2fStack stack = graphics.pose();
                stack.pushMatrix();
                stack.translate(x + (float) -offset / 2 - 15, (float) this.height / 3);
                stack.scale(2);
                graphics.item(this.holderOpenedAdvancement.getKey().value().display().get().icon().create(), 0, 0);
                stack.popMatrix();
            }
    }

    private void startShowAdvancement() {
        if(this.elapsed > 0 && this.elapsed < 1) return;
        int offset = this.showAdvancementOffset + this.showAdvancementOffsetType;
        if(offset != 0) {
            this.startShowAdvancement = 0;
            return;
        }
        this.startShowAdvancement = System.currentTimeMillis();
        this.isShowing = true;
    }

    private void startHideAdvancement() {
        if(this.elapsed > 0 && this.elapsed < 1) return;

        this.startShowAdvancement = System.currentTimeMillis();
        this.isShowing = false;
    }

    private void showAdvancement() {
        this.elapsed = (float)(System.currentTimeMillis() - startShowAdvancement) / this.speedShowAdvancement;

        if(this.elapsed > 1) {
            this.elapsed = 1.0f;
            this.startShowAdvancement = 0;
            this.isShowing = false;
        }

        int endX = -this.width / 4;
        float x = 1.0f - this.elapsed;
        this.showAdvancementOffset = Math.round(endX + -endX * x * x * x);
    }

    private void hideAdvancement() {
        this.elapsed = 1.0f - (float)(System.currentTimeMillis() - startShowAdvancement) / this.speedShowAdvancement;

        if(this.elapsed < 0) {
            this.elapsed = 0.0f;
            this.startShowAdvancement = 0;
            this.isShowing = true;
        }

        int endX = -this.width / 4;
        float x = 1.0f - this.elapsed;
        this.showAdvancementOffset = Math.round(endX + -endX * x * x * x);
    }

    private static boolean isRecipe(AdvancementHolder holder){
        return holder.value().display().isEmpty();
    }

    private static boolean hasProgress(AdvancementProgress progress){
        float percent = progress.getPercent();
        return !(percent == 0.0F || percent == 1.0F);
    }

    private static Map<AdvancementHolder, AdvancementProgress> getAllProgress(Map<AdvancementHolder, AdvancementProgress> progressMap){
        Map<AdvancementHolder, AdvancementProgress> map = new HashMap<>();

        for(Map.Entry<AdvancementHolder, AdvancementProgress> entry : progressMap.entrySet()) {
            if(hasProgress(entry.getValue())) map.put(entry.getKey(), entry.getValue());
        }

        return map;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if(maxScroll <= 0) return false;
        this.scrolledPixels = Mth.clamp(this.scrolledPixels + (int) scrollY * (SCROLL_SPEED / 2), -maxScroll, 0);

        int minSliderY = TOP_POS_INFO;
        int maxSliderY = this.height - TOP_POS_INFO - (SLIDER_HEIGHT + 1);

        this.sliderY = (minSliderY + (int) ((float) Mth.abs(scrolledPixels) / maxScroll * (maxSliderY - minSliderY)));
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if(maxScroll <= 0) return false;
        if(event.button() != 1) return false;

        this.enableShowAdvancement = false;

        int xSliderLine = this.width - THREE_SPACE - SLIDER_LINE_WIDTH + this.showAdvancementOffset;
        this.mouseX = event.x();
        this.mouseY = event.y();

        int minSliderY = TOP_POS_INFO;
        int maxSliderY = this.height - TOP_POS_INFO - (SLIDER_HEIGHT + 1);

        if(this.isScrollingSlider || (this.mouseX > xSliderLine && this.mouseX < xSliderLine + SLIDER_LINE_WIDTH && this.mouseY > this.sliderY && this.mouseY < this.sliderY + SLIDER_HEIGHT)) {
            this.isScrollingSlider = true;


            this.sliderY = Mth.clamp(Mth.floor(mouseY - (double) SLIDER_HEIGHT / 2), minSliderY, maxSliderY);

            float progress = Mth.clamp( (float) ((double) (sliderY - minSliderY) / (double)(maxSliderY - minSliderY)), 0.0F, 1.0F);

            this.scrolledPixels = -(int) (maxScroll * progress);

            return super.mouseDragged(event, dx, dy);
        }

        this.scrolledPixels = Mth.clamp(this.scrolledPixels + (int) dy * (SCROLL_SPEED / 4), -maxScroll, 0);

        this.sliderY = (minSliderY + (int) ((float) Mth.abs(scrolledPixels) / maxScroll * (maxSliderY - minSliderY)));
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if(showCategoryMarks) clickedOnSliderTab();

        int x = LEFT_POS_ADVANCEMENTS_PART + this.showAdvancementOffset;
        int y = TOP_POS_INFO + scrolledPixels;

        if(event.x() > x && event.x() < x + BUTTONS_SIZE &&
            event.y() > y && event.y() < y + BUTTONS_SIZE) {
            Config.open(advancementHolderMap, this, true);
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void mouseMoved(double x, double y) {
        this.mouseX = x;
        this.mouseY = y;

        super.mouseMoved(x, y);
    }

    private void clickedOnSliderTab() {
        if(maxScroll <= 0) return;
        int minSliderY = TOP_POS_INFO;
        int maxSliderY = this.height - TOP_POS_INFO - (SLIDER_HEIGHT + 1);
        int sliderTabX = this.width - THREE_SPACE - SLIDER_LINE_WIDTH + this.showAdvancementOffset;

        for(TabData data : this.advancementHolderMap.values()) {
            int fakeHeight = minSliderY + (int) ((float) data.height / (float) maxScroll * (maxSliderY - minSliderY));

            if(this.mouseX > sliderTabX - CATEGORY_MARK_WIDTH + 4 && this.mouseX < sliderTabX + 2 && this.mouseY > fakeHeight && this.mouseY < fakeHeight + CATEGORY_MARK_HEIGHT) {
                scrolledPixels = -data.height;
                markOffset = scrolledPixels;
                this.sliderY = (minSliderY + (int) ((float) Mth.abs(scrolledPixels) / maxScroll * (maxSliderY - minSliderY)));
                break;
            }
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.isScrollingSlider = false;

        if(enableShowAdvancement) {

            List<AdvancementHolder> progressHolder = progressTabAdvancements.keySet().stream().toList();
            for(int i = 0; i < progressHolder.size(); i++) {
                int y = ADVANCEMENT_OFFSET_Y + (ADVANCEMENT_HEIGHT * i) + IN_CATEGORY_OFFSET * i + scrolledPixels;
                int offset = this.showAdvancementOffset;
                boolean highlighted = mouseX > LEFT_POS_ADVANCEMENTS_PART + offset && mouseX < LEFT_POS_ADVANCEMENTS_PART + ADVANCEMENT_WIDTH + this.additionalWidthAdvancements - 34 + offset && mouseY > y && mouseY < y + ADVANCEMENT_HEIGHT;
                if (highlighted && !this.isShowing && progressHolder.get(i).equals(this.holderOpenedAdvancement.getKey())) {
                    this.startHideAdvancement();
                } else if (highlighted) {
                    this.startShowAdvancement();
                    AdvancementHolder holder = progressHolder.get(i);
                    this.holderOpenedAdvancement = Map.entry(holder, progressTabAdvancements.get(holder));
                }
            }

            for (TabData data : advancementHolderMap.values()) {
                List<AdvancementHolder> holders = data.map.keySet().stream().toList();
                for (int c = 0; c < data.map.size(); c++) {
                    int y = data.height + ADVANCEMENT_OFFSET_Y + (ADVANCEMENT_HEIGHT * c) + IN_CATEGORY_OFFSET * c + scrolledPixels;

                    int offset = this.showAdvancementOffset;
                    boolean highlighted = mouseX > LEFT_POS_ADVANCEMENTS_PART + offset && mouseX < LEFT_POS_ADVANCEMENTS_PART + ADVANCEMENT_WIDTH + this.additionalWidthAdvancements - 34 + offset && mouseY > y && mouseY < y + ADVANCEMENT_HEIGHT;

                    if (highlighted && !this.isShowing && holders.get(c).equals(this.holderOpenedAdvancement.getKey())) {
                        this.startHideAdvancement();
                    } else if (highlighted) {
                        this.startShowAdvancement();
                        AdvancementHolder holder = holders.get(c);
                        this.holderOpenedAdvancement = Map.entry(holder, advancements.progress().get(holder));
                    }
                }
            }
        }

        this.enableShowAdvancement = true;
        return super.mouseReleased(event);
    }

    private void update() {
        BedrockAdvancementScreen.LOGGER.debug("Bedrock Advancements Screen has updated!");
        this.offsetUpdated = false;
        this.pressedCategoryNames = false;
        this.advancementHolderMap.clear();
        this.progressTabAdvancements.clear();
        this.nextCategoryOffset = 0;
        this.advancementCount = 0;
        this.advancementCompleted = 0;

        Map<AdvancementNode, AdvancementTab> oldTabs = Map.copyOf(this.tabs);

        this.tabs.clear();

        AdvancementTree tree = this.advancements.tree();

        for(AdvancementNode root : tree.roots()) {
            if(!tabs.containsKey(root)) {
                AdvancementTab tab = AdvancementTab.create(this.minecraft, null, this.tabs.size(), root);
                if(tab != null) {
                    AdvancementTab oldTab =  oldTabs.get(root);
                    if(oldTab != null) {
                        tab.copyPosition(oldTab);
                    }
                    this.tabs.put(root, tab);
                }
            }
        }

        Map<AdvancementHolder, AdvancementProgress> map = new HashMap<>(this.advancements.progress());
        map.keySet().removeIf(AdvancementsScreen::isRecipe);

        Set<AdvancementProgress> inProgressList = new HashSet<>(map.values());
        inProgressList.removeIf(progress -> (progress.getPercent() == 1.0f || progress.getPercent() == 0.0F));
        advancementInProgress = inProgressList.size();
        if(advancementInProgress == 0) this.nextCategoryOffset = 0;
        else this.nextCategoryOffset += ADVANCEMENT_OFFSET_Y + (ADVANCEMENT_HEIGHT * (advancementInProgress - 1)) + IN_CATEGORY_OFFSET * advancementInProgress;
        map.values().removeIf(progress -> progress.getPercent() < 1.0f);
        this.advancementCompleted = map.size();

        this.points = 0;
        for(AdvancementHolder holder : map.keySet()) {
            Optional<DisplayInfo> displayInfo = holder.value().display();
            if(displayInfo.isPresent()) {
                String name = displayInfo.get().type().name();
                switch (name) {
                    case "TASK" -> this.points += 10;
                    case "GOAL" -> this.points += 15;
                    case "CHALLENGE" -> this.points += 20;
                }
            }
        }

        Map<AdvancementHolder, AdvancementProgress> inProgress = advancements.progress();

            this.progressTabAdvancements = getAllProgress(inProgress);
            this.progressTabAdvancements.keySet().removeIf(AdvancementsScreen::isRecipe);

        for(AdvancementTab tab : this.tabs.values()){
            Map<AdvancementHolder, AdvancementProgress> advancementsInTab = new LinkedHashMap<>();
            Map<AdvancementHolder, AdvancementProgress> completedAdvancementsInTab = new LinkedHashMap<>();

            Set<AdvancementNode> nodes = tabs.keySet();
            for(AdvancementNode node : nodes) {
                if(this.tabs.get(node).equals(tab)) {
                    Queue<AdvancementNode> children = new ArrayDeque<>();
                    children.add(node);

                    while (!children.isEmpty()) {
                        for (AdvancementNode node1 : children.poll().children()) {
                            if(!advancementsInTab.containsKey(node1.holder())) {
                                AdvancementProgress progress = inProgress.getOrDefault(node1.holder(), new AdvancementProgress());
                                if(progress.isDone()) completedAdvancementsInTab.put(node1.holder(), progress);
                                else advancementsInTab.put(node1.holder(), progress);
                                children.add(node1);
                            }
                        }
                    }
                    advancementsInTab.put(node.holder(), inProgress.getOrDefault(node.holder(), new AdvancementProgress()));
                }
            }

            advancementsInTab.putAll(completedAdvancementsInTab);
            advancementsInTab.keySet().removeIf(AdvancementsScreen::isRecipe);

            advancementHolderMap.put(tab, new TabData(advancementsInTab, Config.tabColors.getOrDefault(tab.getRootAdvancement().id().toString(), level == null ? 0xFFDDDDDD : this.level.getRandom().nextInt(0xFF000000, 0xFFDDDDDD)), this.nextCategoryOffset, tab.getTitle()));

            int advancementCount = advancementsInTab.size();
            this.advancementCount += advancementCount;
            this.nextCategoryOffset += ADVANCEMENT_OFFSET_Y + (ADVANCEMENT_HEIGHT * (advancementCount - 1)) + IN_CATEGORY_OFFSET * advancementCount;
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if(BedrockAdvancementScreen.showCategoryNames.matches(event) && showCategoryNames) {
            this.pressedCategoryNames = true;
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if(BedrockAdvancementScreen.showCategoryNames.matches(event) && showCategoryNames) {
            this.pressedCategoryNames = false;
        }
        return super.keyReleased(event);
    }

    private void widthCalc() {
        int advancementsWidth = this.width - (LEFT_POS_ADVANCEMENTS_PART + ADVANCEMENT_WIDTH);
        int sliderWidth = this.width - (this.width - THREE_SPACE - SLIDER_LINE_WIDTH + SLIDER_LINE_WIDTH / 2 - 20);

        int d = advancementsWidth - sliderWidth;
        if(d > 20) {
            this.additionalWidthAdvancements = d - 20;
        } else {
            additionalWidthAdvancements = d;
        }
        this.offsetUpdated = true;
    }

    @Override
    public void onAdvancementsCleared() {
        update();
    }

    @Override
    public void onAdvancementsUpdated() {
        update();
    }

    @Override
    public void removed() {
        this.advancements.setListener(null);
        super.removed();
    }

    public static Map<AdvancementTab, TabData> getAdvancementHolderMap() {
        return advancementHolderMap == null ? Map.of() : advancementHolderMap;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.lastScreen);
    }

    @Override
    public void onSelectedTabChanged(@Nullable AdvancementHolder selectedTab) {}
}