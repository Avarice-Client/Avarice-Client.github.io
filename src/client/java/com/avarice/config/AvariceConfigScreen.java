package com.avarice.config;

import com.avarice.handler.MacroHandler;
import com.avarice.helpers.PerformanceManager;
import com.avarice.util.DebugUtils;
import com.avarice.util.LogUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class AvariceConfigScreen extends Screen {

    private record SectionLabel(String text, int y) {
    }

    private enum Tab { FARMING, FAILSAFES, PERFORMANCE, MISC, DEBUG }

    private static final int TAB_Y = 22;
    private static final int TAB_H = 18;
    private static final int TAB_W = 88;
    private static final int CONTENT_Y = 52;
    private static final int ROW_H = 24;
    private static final int SECTION_H = 14;
    private static final int TOGGLE_W = 200;
    private static final int TOGGLE_H = 20;
    private static final int COLUMN_GAP = 12;
    private static final int SCROLL_STEP = 20;
    private static final float UNDERLINE_SPEED = 0.12f;
    private static final int STAR_COUNT = 55;
    private static final Random RNG = new Random();

    private static class Star {
        float x;
        float y;
        float speed;
        float opacity;
        float size;

        Star(float x, float y, float speed, float opacity, float size) {
            this.x = x;
            this.y = y;
            this.speed = speed;
            this.opacity = opacity;
            this.size = size;
        }
    }

    private final Screen parent;
    private final List<Star> stars = new ArrayList<>();
    private final List<SectionLabel> sectionLabels = new ArrayList<>();
    private final List<ClickableWidget> fixedWidgets = new ArrayList<>();
    private final List<ClickableWidget> contentWidgets = new ArrayList<>();

    private Tab activeTab = Tab.FARMING;
    private long openTime = 0L;
    private float underlineProgress = 1f;
    private int underlineFromX = 0;
    private int underlineToX = 0;
    private int scrollOffset = 0;
    private int maxScroll = 0;

    public AvariceConfigScreen(Screen parent) {
        super(Text.literal("Avarice Config"));
        this.parent = parent;
    }

    public static Screen create(Screen parent) {
        return new AvariceConfigScreen(parent);
    }

    @Override
    protected void init() {
        if (openTime == 0L) {
            openTime = System.currentTimeMillis();
        }

        if (stars.isEmpty()) {
            for (int i = 0; i < STAR_COUNT; i++) {
                stars.add(new Star(
                        RNG.nextFloat() * width,
                        RNG.nextFloat() * height,
                        0.05f + RNG.nextFloat() * 0.15f,
                        0.15f + RNG.nextFloat() * 0.5f,
                        RNG.nextFloat() < 0.3f ? 2f : 1f
                ));
            }
        }

        sectionLabels.clear();
        fixedWidgets.clear();
        contentWidgets.clear();

        underlineToX = tabX(activeTab);
        if (underlineFromX == 0) {
            underlineFromX = underlineToX;
        }

        buildTabs();
        int contentBottom = buildContent();
        maxScroll = Math.max(0, contentBottom - contentViewportBottom());
        if (scrollOffset > maxScroll) {
            scrollOffset = maxScroll;
            rebuildWidgets();
        }
    }

    private void buildTabs() {
        Tab[] tabs = Tab.values();
        String[] labels = { "Farming", "Failsafes", "Performance", "Misc", "Debug" };

        for (int i = 0; i < tabs.length; i++) {
            Tab tab = tabs[i];
            boolean active = tab == activeTab;
            Text label = Text.literal(labels[i]).formatted(active ? Formatting.GOLD : Formatting.GRAY);
            registerFixedWidget(ButtonWidget.builder(label, btn -> switchTab(tab))
                    .dimensions(tabX(tab), TAB_Y, TAB_W, TAB_H)
                    .build());
        }
    }

    private int buildContent() {
        int contentBottom = switch (activeTab) {
            case FARMING -> buildFarming();
            case FAILSAFES -> buildFailsafes();
            case PERFORMANCE -> buildPerformance();
            case MISC -> buildMisc();
            case DEBUG -> buildDebug();
        };

        registerFixedWidget(ButtonWidget.builder(Text.literal("Back"), btn -> {
                    AvariceConfig.INSTANCE.save();
                    MinecraftClient.getInstance().setScreen(parent);
                })
                .dimensions(width / 2 - 50, height - 28, 100, 20)
                .build());

        return contentBottom;
    }

    private int buildFarming() {
        int y = CONTENT_Y;

        addToggle("Enable Farming Macro", AvariceConfig.INSTANCE.farmingEnabled, y,
                v -> AvariceConfig.INSTANCE.farmingEnabled = v);
        y += ROW_H;

        String cropLabel = AvariceConfig.INSTANCE.cropType == 0
                ? "S-Shape (Wheat/Carrot/Potato/NW)"
                : "MelonKingde (Melon/Pumpkin)";

        registerContentWidget(ButtonWidget.builder(
                        Text.literal("Crop Type  >  " + cropLabel),
                        btn -> {
                            AvariceConfig.INSTANCE.cropType = AvariceConfig.INSTANCE.cropType == 0 ? 1 : 0;
                            AvariceConfig.INSTANCE.save();
                            rebuildWidgets();
                        })
                .dimensions(centerX(), contentY(y), TOGGLE_W, TOGGLE_H)
                .build());
        y += ROW_H;

        addToggle("Auto Kill Pests", AvariceConfig.INSTANCE.autoKillPests, y,
                v -> AvariceConfig.INSTANCE.autoKillPests = v);
        y += ROW_H;

        addToggle("Use Mousepad", AvariceConfig.INSTANCE.useMousepad, y,
                v -> AvariceConfig.INSTANCE.useMousepad = v);
        y += ROW_H;

        addToggle("Hold W While Farming", AvariceConfig.INSTANCE.holdWWhileFarming, y,
                v -> AvariceConfig.INSTANCE.holdWWhileFarming = v);
        y += ROW_H;

        String rewarpLabel = AvariceConfig.INSTANCE.hasRewarpPoint
                ? String.format("Rewarp  >  %.0f, %.0f, %.0f",
                AvariceConfig.INSTANCE.rewarpX,
                AvariceConfig.INSTANCE.rewarpY,
                AvariceConfig.INSTANCE.rewarpZ)
                : "Add Rewarp Point  >  not set";

        registerContentWidget(ButtonWidget.builder(
                        Text.literal(rewarpLabel),
                        btn -> {
                            MinecraftClient mc = MinecraftClient.getInstance();
                            if (mc.player != null) {
                                BlockPos pos = mc.player.getBlockPos();
                                AvariceConfig.INSTANCE.setRewarpPoint(pos);
                                LogUtils.sendSuccess("Saved rewarp point at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
                                rebuildWidgets();
                            }
                        })
                .dimensions(centerX(), contentY(y), TOGGLE_W, TOGGLE_H)
                .build());

        return y + TOGGLE_H;
    }

    private int buildFailsafes() {
        int y = CONTENT_Y;
        int leftX = columnLeftX();
        int rightX = columnRightX();
        int columnWidth = columnWidth();

        addToggle("Rotation Check", AvariceConfig.INSTANCE.rotationCheckFailsafe, leftX, y, columnWidth,
                v -> AvariceConfig.INSTANCE.rotationCheckFailsafe = v);
        addToggle("Teleport Check", AvariceConfig.INSTANCE.teleportCheckFailsafe, rightX, y, columnWidth,
                v -> AvariceConfig.INSTANCE.teleportCheckFailsafe = v);
        y += ROW_H;

        addSensitivitySlider("Rotation Sensitivity", AvariceConfig.INSTANCE.rotationCheckSensitivity, leftX, y, columnWidth,
                v -> AvariceConfig.INSTANCE.rotationCheckSensitivity = v);
        addSensitivitySlider("Teleport Sensitivity", AvariceConfig.INSTANCE.teleportCheckSensitivity, rightX, y, columnWidth,
                v -> AvariceConfig.INSTANCE.teleportCheckSensitivity = v);
        y += ROW_H;

        addToggle("GUI Open Check", AvariceConfig.INSTANCE.guiOpenFailsafe, leftX, y, columnWidth,
                v -> AvariceConfig.INSTANCE.guiOpenFailsafe = v);
        addToggle("Bedrock Check", AvariceConfig.INSTANCE.bedrockCheckFailsafe, rightX, y, columnWidth,
                v -> AvariceConfig.INSTANCE.bedrockCheckFailsafe = v);
        y += ROW_H;

        addToggle("Stuck Movement", AvariceConfig.INSTANCE.stuckMovementFailsafe, leftX, y, columnWidth,
                v -> AvariceConfig.INSTANCE.stuckMovementFailsafe = v);
        addToggle("Random Pause", AvariceConfig.INSTANCE.randomPauseFailsafe, rightX, y, columnWidth,
                v -> AvariceConfig.INSTANCE.randomPauseFailsafe = v);
        y += ROW_H;

        addSectionLabel("Notifications", y);
        y += SECTION_H;

        addChoiceButton("Notify Sound", notifySoundLabel(), leftX, y, columnWidth, () -> {
            AvariceConfig.INSTANCE.notifySound = (AvariceConfig.INSTANCE.notifySound + 1) % 3;
        });
        addToggle("Send Desktop Notifications", AvariceConfig.INSTANCE.sendDesktopNotifications, rightX, y, columnWidth,
                v -> AvariceConfig.INSTANCE.sendDesktopNotifications = v);
        y += ROW_H;

        addSectionLabel("Auto Reactions", y);
        y += SECTION_H;

        addToggle("Auto Movement", AvariceConfig.INSTANCE.autoMovementReaction, leftX, y, columnWidth,
                v -> AvariceConfig.INSTANCE.autoMovementReaction = v);
        addToggle("Send Chat Messages", AvariceConfig.INSTANCE.sendChatMessagesReaction, rightX, y, columnWidth,
                v -> AvariceConfig.INSTANCE.sendChatMessagesReaction = v);
        y += ROW_H;

        addToggle("Restart Macro After Check", AvariceConfig.INSTANCE.restartMacroAfterCheck, y,
                v -> AvariceConfig.INSTANCE.restartMacroAfterCheck = v);

        return y + TOGGLE_H;
    }

    private int buildPerformance() {
        int y = CONTENT_Y;
        addToggle("Stop Render Crops While Farming", AvariceConfig.INSTANCE.stopRenderCropsWhilePerforming, y,
                v -> AvariceConfig.INSTANCE.stopRenderCropsWhilePerforming = v);
        y += ROW_H;
        addToggle("Mute Game", AvariceConfig.INSTANCE.muteGame, y, v -> AvariceConfig.INSTANCE.muteGame = v);
        y += ROW_H;
        addToggle("Lower Video Settings", AvariceConfig.INSTANCE.lowerVideoSettings, y,
                v -> AvariceConfig.INSTANCE.lowerVideoSettings = v);
        return y + TOGGLE_H;
    }

    private int buildMisc() {
        int y = CONTENT_Y;
        addToggle("Enable HUD", AvariceConfig.INSTANCE.hudEnabled, y, v -> AvariceConfig.INSTANCE.hudEnabled = v);
        y += ROW_H;
        addToggle("Ungrab Mouse On Start", AvariceConfig.INSTANCE.ungrabMouse, y, v -> AvariceConfig.INSTANCE.ungrabMouse = v);
        y += ROW_H;
        addToggle("Inventory Overlay", AvariceConfig.INSTANCE.inventoryOverlayEnabled, y, v -> AvariceConfig.INSTANCE.inventoryOverlayEnabled = v);
        y += ROW_H;
        addToggle("Enable Free Look", AvariceConfig.INSTANCE.freeLookEnabled, y, v -> AvariceConfig.INSTANCE.freeLookEnabled = v);
        return y + TOGGLE_H;
    }

    private int buildDebug() {
        int y = CONTENT_Y;
        int leftX = columnLeftX();
        int rightX = columnRightX();
        int columnWidth = columnWidth();

        addToggle("Enable Debug Mode", AvariceConfig.INSTANCE.debugMode, y,
                v -> AvariceConfig.INSTANCE.debugMode = v);
        y += ROW_H;

        addSectionLabel("Debug Tools", y);
        y += SECTION_H;

        addChoiceButton("Failsafe Type", selectedFailsafeTestLabel(), leftX, y, columnWidth, () -> {
            AvariceConfig.INSTANCE.selectedFailsafeTest =
                    (AvariceConfig.INSTANCE.selectedFailsafeTest + 1) % MacroHandler.FAILSAFE_TEST_TYPES.length;
        });
        y += ROW_H;

        addActionButton("Trigger Failsafe", rightX, y, columnWidth, () ->
                MacroHandler.triggerFailsafeTest(AvariceConfig.INSTANCE.selectedFailsafeTest));
        addActionButton("Open Logs Folder", leftX, y, columnWidth, DebugUtils::openLogsFolder);

        return y + TOGGLE_H;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float t = (now - openTime) / 1000f;
        int w = width;
        int h = height;

        underlineProgress = Math.min(1f, underlineProgress + UNDERLINE_SPEED);

        float wave = (float) (Math.sin(t * 0.25) * 0.5 + 0.5);
        int topColor = lerpColor(0xFF080808, 0xFF110E00, wave);
        int botColor = lerpColor(0xFF0C0C0C, 0xFF1C1500, wave);
        ctx.fillGradient(0, 0, w, h, topColor, botColor);

        ctx.fillGradient(0, 0, 3, h, 0x88FFB800, 0x22FFB800);
        ctx.fillGradient(w - 3, 0, w, h, 0x22FFB800, 0x88FFB800);

        for (Star s : stars) {
            s.y -= s.speed * delta;
            if (s.y < -2) s.y = h + 2;
            float twinkle = (float) (Math.sin(t * 1.7 + s.x * 0.13) * 0.25 + 0.75);
            int alpha = (int) (s.opacity * twinkle * 255);
            int col = (alpha << 24) | 0xFFCC44;
            int sz = (int) s.size;
            ctx.fill((int) s.x, (int) s.y, (int) s.x + sz, (int) s.y + sz, col);
        }

        ctx.fillGradient(0, 0, w, TAB_Y + TAB_H + 6, 0xDD000000, 0x88000000);
        ctx.fillGradient(0, TAB_Y + TAB_H + 4, w, TAB_Y + TAB_H + 5, 0x00FFB800, 0xFFFFB800);
        ctx.fillGradient(0, TAB_Y + TAB_H + 5, w, TAB_Y + TAB_H + 6, 0xFFFFB800, 0x00FFB800);

        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Avarice Config").formatted(Formatting.GOLD), w / 2, 6, 0xFFFFFF);

        ctx.fillGradient(6, CONTENT_Y - 4, w - 6, h - 34, 0x88000000, 0x44000000);
        ctx.fill(6, CONTENT_Y - 4, w - 6, CONTENT_Y - 3, 0x33FFB800);
        ctx.fill(6, h - 34, w - 6, h - 33, 0x33FFB800);

        int underlineX = (int) lerpF(underlineFromX, underlineToX, easeOut(underlineProgress));
        int underlineY = TAB_Y + TAB_H;
        ctx.fill(underlineX, underlineY, underlineX + TAB_W, underlineY + 1, 0x44FFB800);
        ctx.fill(underlineX, underlineY + 1, underlineX + TAB_W, underlineY + 2, 0xFFFFB800);
        ctx.fill(underlineX + 4, underlineY + 2, underlineX + TAB_W - 4, underlineY + 3, 0x22FFB800);

        for (ClickableWidget widget : fixedWidgets) {
            widget.render(ctx, mouseX, mouseY, delta);
        }

        ctx.enableScissor(6, CONTENT_Y - 4, w - 6, contentViewportBottom());
        for (SectionLabel label : sectionLabels) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(label.text()).formatted(Formatting.YELLOW), w / 2, label.y(), 0xFFD98A);
        }
        for (ClickableWidget widget : contentWidgets) {
            widget.render(ctx, mouseX, mouseY, delta);
        }
        ctx.disableScissor();

        renderScrollbar(ctx);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (maxScroll <= 0) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }

        int newOffset = clamp(scrollOffset - (int) Math.round(verticalAmount * SCROLL_STEP), 0, maxScroll);
        if (newOffset != scrollOffset) {
            scrollOffset = newOffset;
            rebuildWidgets();
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void close() {
        AvariceConfig.INSTANCE.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    private <T extends ClickableWidget> T registerFixedWidget(T widget) {
        fixedWidgets.add(widget);
        return addDrawableChild(widget);
    }

    private <T extends ClickableWidget> T registerContentWidget(T widget) {
        contentWidgets.add(widget);
        return addDrawableChild(widget);
    }

    private void addToggle(String label, boolean current, int y,
                           java.util.function.Consumer<Boolean> setter) {
        addToggle(label, current, centerX(), y, TOGGLE_W, setter);
    }

    private void addToggle(String label, boolean current, int x, int y, int width,
                           java.util.function.Consumer<Boolean> setter) {
        Text value = Text.literal(current ? "ON" : "OFF")
                .formatted(current ? Formatting.GREEN : Formatting.RED);
        registerContentWidget(ButtonWidget.builder(
                        Text.literal(label + "  >  ").append(value),
                        btn -> {
                            setter.accept(!current);
                            AvariceConfig.INSTANCE.save();
                            PerformanceManager.sync(MinecraftClient.getInstance());
                            rebuildWidgets();
                        })
                .dimensions(x, contentY(y), width, TOGGLE_H)
                .build());
    }

    private void addSensitivitySlider(String label, double currentValue, int y,
                                      java.util.function.Consumer<Double> setter) {
        addSensitivitySlider(label, currentValue, centerX(), y, TOGGLE_W, setter);
    }

    private void addSensitivitySlider(String label, double currentValue, int x, int y, int width,
                                      java.util.function.Consumer<Double> setter) {
        registerContentWidget(new SensitivitySlider(x, contentY(y), width, TOGGLE_H, label, currentValue, setter));
    }

    private void addChoiceButton(String label, String currentValue, int x, int y, int width, Runnable onPress) {
        registerContentWidget(ButtonWidget.builder(
                        Text.literal(label + "  >  " + currentValue),
                        btn -> {
                            onPress.run();
                            AvariceConfig.INSTANCE.save();
                            rebuildWidgets();
                        })
                .dimensions(x, contentY(y), width, TOGGLE_H)
                .build());
    }

    private void addActionButton(String label, int x, int y, int width, Runnable onPress) {
        registerContentWidget(ButtonWidget.builder(
                        Text.literal(label),
                        btn -> onPress.run())
                .dimensions(x, contentY(y), width, TOGGLE_H)
                .build());
    }

    private void addSectionLabel(String label, int y) {
        sectionLabels.add(new SectionLabel(label, contentY(y)));
    }

    private void rebuildWidgets() {
        clearChildren();
        init();
    }

    private int contentY(int logicalY) {
        return logicalY - scrollOffset;
    }

    private int contentViewportBottom() {
        return height - 44;
    }

    private int centerX() {
        return width / 2 - TOGGLE_W / 2;
    }

    private int columnWidth() {
        return Math.min(190, (width - 48) / 2);
    }

    private int columnLeftX() {
        int totalWidth = columnWidth() * 2 + COLUMN_GAP;
        return width / 2 - totalWidth / 2;
    }

    private int columnRightX() {
        return columnLeftX() + columnWidth() + COLUMN_GAP;
    }

    private int tabX(Tab tab) {
        return 10 + tab.ordinal() * (TAB_W + 4);
    }

    private void switchTab(Tab tab) {
        if (tab == activeTab) return;
        underlineFromX = (int) lerpF(underlineFromX, underlineToX, underlineProgress);
        underlineToX = tabX(tab);
        underlineProgress = 0f;
        activeTab = tab;
        scrollOffset = 0;
        maxScroll = 0;
        rebuildWidgets();
    }

    private void renderScrollbar(DrawContext ctx) {
        if (maxScroll <= 0) {
            return;
        }

        int trackTop = CONTENT_Y;
        int trackBottom = contentViewportBottom();
        int trackHeight = trackBottom - trackTop;
        int thumbHeight = Math.max(24, trackHeight * trackHeight / (trackHeight + maxScroll));
        int thumbOffset = (trackHeight - thumbHeight) * scrollOffset / maxScroll;
        int x1 = width - 10;
        int x2 = width - 7;

        ctx.fill(x1, trackTop, x2, trackBottom, 0x33000000);
        ctx.fill(x1, trackTop + thumbOffset, x2, trackTop + thumbOffset + thumbHeight, 0xAAFFB800);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float lerpF(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float easeOut(float t) {
        return 1f - (1f - t) * (1f - t);
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF;
        int ag = (a >> 8) & 0xFF;
        int ab = a & 0xFF;
        int aa = (a >> 24) & 0xFF;
        int br = (b >> 16) & 0xFF;
        int bg = (b >> 8) & 0xFF;
        int bb = b & 0xFF;
        int ba = (b >> 24) & 0xFF;
        return ((int) (aa + (ba - aa) * t) << 24)
                | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8)
                | (int) (ab + (bb - ab) * t);
    }

    private static String sensitivityText(String label, double value) {
        int percent = (int) Math.round(value * 100.0);
        return label + "  >  " + percent + "%";
    }

    private String notifySoundLabel() {
        return switch (AvariceConfig.INSTANCE.notifySound) {
            case 0 -> "Anvil";
            case 1 -> "Bell";
            default -> "None";
        };
    }

    private String selectedFailsafeTestLabel() {
        int index = Math.max(0, Math.min(
                AvariceConfig.INSTANCE.selectedFailsafeTest,
                MacroHandler.FAILSAFE_TEST_TYPES.length - 1
        ));
        return MacroHandler.FAILSAFE_TEST_TYPES[index];
    }

    private final class SensitivitySlider extends SliderWidget {
        private final String label;
        private final java.util.function.Consumer<Double> setter;

        private SensitivitySlider(int x, int y, int width, int height, String label,
                                  double value, java.util.function.Consumer<Double> setter) {
            super(x, y, width, height, Text.literal(""), value);
            this.label = label;
            this.setter = setter;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(sensitivityText(label, value)));
        }

        @Override
        protected void applyValue() {
            setter.accept(value);
            AvariceConfig.INSTANCE.save();
        }
    }
}
