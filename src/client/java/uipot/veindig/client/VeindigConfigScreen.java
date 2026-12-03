package uipot.veindig.client;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import uipot.veindig.UipotSVeindig;
import uipot.veindig.VeindigConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VeindigConfigScreen extends Screen {
    private static final Identifier ICON_TEXTURE = UipotSVeindig.id("icon.png");
    private final Screen parent;

    private int maxBlocks;
    private double durabilityMult;
    private double hungerMult;
    private boolean preventToolBreak;
    private boolean allowEmptyHand;
    private boolean enableRightClick;
    private int red;
    private int green;
    private int blue;
    private String blacklistText;
    private String whitelistText;

    private double scrollAmount = 0.0;
    private int maxScroll = 0;
    private final List<ScrollEntry> scrollEntries = new ArrayList<>();

    private record ScrollEntry(AbstractWidget widget, int baseY) {}

    public VeindigConfigScreen(Screen parent) {
        super(Component.literal("uipot's VeinDig Config"));
        this.parent = parent;
        this.maxBlocks = VeindigConfig.INSTANCE.maxBlocks;
        this.durabilityMult = VeindigConfig.INSTANCE.durabilityMultiplier;
        this.hungerMult = VeindigConfig.INSTANCE.hungerMultiplier;
        this.preventToolBreak = VeindigConfig.INSTANCE.preventToolBreak;
        this.allowEmptyHand = VeindigConfig.INSTANCE.allowEmptyHand;
        this.enableRightClick = VeindigConfig.INSTANCE.enableRightClick;
        this.red = VeindigConfig.INSTANCE.highlightRed;
        this.green = VeindigConfig.INSTANCE.highlightGreen;
        this.blue = VeindigConfig.INSTANCE.highlightBlue;
        this.blacklistText = String.join(", ", VeindigConfig.INSTANCE.blacklist);
        this.whitelistText = String.join(", ", VeindigConfig.INSTANCE.whitelist);
    }

    @Override
    protected void init() {
        this.scrollEntries.clear();

        int centerX = this.width / 2;
        int y = 32;
        int w = 220;
        int h = 20;
        int gap = 24;

// icon
        int titleWidth = this.font.width(this.title);
        int totalHeaderWidth = 16 + 5 + titleWidth;
        int headerStartX = centerX - totalHeaderWidth / 2;
        ImageWidget iconWidget = ImageWidget.texture(16, 16, ICON_TEXTURE, 16, 16);
        iconWidget.setPosition(headerStartX, 7);
        this.addRenderableOnly(iconWidget);
        this.addRenderableWidget(new StringWidget(headerStartX + 21, 11, titleWidth, 12, this.title, this.font));

// done button
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> this.onClose())
                .bounds(this.width - 68, 5, 60, 20)
                .build());

// scroll
        addScrollable(new IntSlider(centerX - w / 2, y, w, h, "Max Blocks", 1, 256, maxBlocks, val -> maxBlocks = val));
        y += gap;

        addScrollable(new DoubleSlider(centerX - w / 2, y, w, h, "Durability Mult", 0.0, 5.0, durabilityMult, val -> durabilityMult = val));
        y += gap;

        addScrollable(new DoubleSlider(centerX - w / 2, y, w, h, "Hunger Mult", 0.0, 5.0, hungerMult, val -> hungerMult = val));
        y += gap;

        addScrollable(Button.builder(
             Component.literal("Prevent Tool Break: " + (preventToolBreak ? "ON" : "OFF")),
             btn -> {
                 preventToolBreak = !preventToolBreak;
                 btn.setMessage(Component.literal("Prevent Tool Break: " + (preventToolBreak ? "ON" : "OFF")));
             }
        ).bounds(centerX - w / 2, y, w, h).build());
        y += gap;

        addScrollable(Button.builder(
                Component.literal("Allow Empty Hand: " + (allowEmptyHand ? "ON" : "OFF")),
                btn -> {
                    allowEmptyHand = !allowEmptyHand;
                    btn.setMessage(Component.literal("Allow Empty Hand: " + (allowEmptyHand ? "ON" : "OFF")));
                }
        ).bounds(centerX - w / 2, y, w, h).build());
        y += gap;

        addScrollable(Button.builder(
                Component.literal("Allow Right-Click Interactions: " + (enableRightClick ? "ON" : "OFF")),
                btn -> {
                    enableRightClick = !enableRightClick;
                    btn.setMessage(Component.literal("Allow Right-Click Interactions: " + (enableRightClick ? "ON" : "OFF")));
                }
        ).bounds(centerX - w / 2, y, w, h).build());
        y += gap + 4;

        addScrollable(new IntSlider(centerX - w / 2, y, w, h, "Highlight Red (R)", 0, 255, red, val -> red = val));
        y += gap;

        addScrollable(new IntSlider(centerX - w / 2, y, w, h, "Highlight Green (G)", 0, 255, green, val -> green = val));
        y += gap;

        addScrollable(new IntSlider(centerX - w / 2, y, w, h, "Highlight Blue (B)", 0, 255, blue, val -> blue = val));
        y += gap + 6;

// blacklist
        addScrollable(new StringWidget(centerX - w / 2, y, w, 10, Component.literal("Blacklist (comma separated):"), this.font));
        y += 12;
        MultiLineEditBox blacklistBox = MultiLineEditBox.builder()
                .setX(centerX - w / 2)
                .setY(y)
                .build(this.font, w, 36, Component.literal("Blacklist"));
        blacklistBox.setValue(blacklistText);
        blacklistBox.setValueListener(val -> blacklistText = val);
        addScrollable(blacklistBox);
        y += 42;

// whitelist
        addScrollable(new StringWidget(centerX - w / 2, y, w, 10, Component.literal("Whitelist (overrides blacklist):"), this.font));
        y += 12;
        MultiLineEditBox whitelistBox = MultiLineEditBox.builder()
                .setX(centerX - w / 2)
                .setY(y)
                .build(this.font, w, 36, Component.literal("Whitelist"));
        whitelistBox.setValue(whitelistText);
        whitelistBox.setValueListener(val -> whitelistText = val);
        addScrollable(whitelistBox);
        y += 42;

// max scroll
        int visibleBottom = this.height - 10;
        this.maxScroll = Math.max(0, y - visibleBottom);
        this.scrollAmount = Math.clamp(this.scrollAmount, 0.0, this.maxScroll);
        updateScrollPositions();
    }

    private void addScrollable(AbstractWidget widget) {
        this.scrollEntries.add(new ScrollEntry(widget, widget.getY()));
        this.addRenderableWidget(widget);
    }

    private void updateScrollPositions() {
        int topLimit = 28;
        int bottomLimit = this.height - 8;
        for (ScrollEntry entry : this.scrollEntries) {
            int newY = entry.baseY - (int) Math.round(this.scrollAmount);
            entry.widget.setY(newY);
            boolean visible = (newY + entry.widget.getHeight() > topLimit) && (newY < bottomLimit);
            entry.widget.visible = visible;
            entry.widget.active = visible;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.maxScroll > 0) {
            this.scrollAmount = Math.clamp(this.scrollAmount - scrollY * 18.0, 0.0, this.maxScroll);
            updateScrollPositions();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void saveConfig() {
        VeindigConfig.INSTANCE.maxBlocks = maxBlocks;
        VeindigConfig.INSTANCE.durabilityMultiplier = durabilityMult;
        VeindigConfig.INSTANCE.hungerMultiplier = hungerMult;
        VeindigConfig.INSTANCE.preventToolBreak = preventToolBreak;
        VeindigConfig.INSTANCE.allowEmptyHand = allowEmptyHand;
        VeindigConfig.INSTANCE.enableRightClick = enableRightClick;
        VeindigConfig.INSTANCE.highlightRed = red;
        VeindigConfig.INSTANCE.highlightGreen = green;
        VeindigConfig.INSTANCE.highlightBlue = blue;
        VeindigConfig.INSTANCE.blacklist = parseList(blacklistText);
        VeindigConfig.INSTANCE.whitelist = parseList(whitelistText);
        VeindigConfig.save();
    }

    private static List<String> parseList(String raw) {
        List<String> result = new ArrayList<>();
        if (raw == null || raw.isBlank()) return result;
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    @Override
    public void onClose() {
        saveConfig();
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    private static class IntSlider extends AbstractSliderButton {
        private final String label;
        private final int min;
        private final int max;
        private final java.util.function.IntConsumer onChange;

        public IntSlider(int x, int y, int w, int h, String label, int min, int max, int initial, java.util.function.IntConsumer onChange) {
            super(x, y, w, h, Component.empty(), (double) (initial - min) / (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            updateMessage();
        }

        private int getIntValue() {
            return (int) Math.round(min + this.value * (max - min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(label + ": " + getIntValue()));
        }

        @Override
        protected void applyValue() {
            onChange.accept(getIntValue());
        }
    }

    private static class DoubleSlider extends AbstractSliderButton {
        private final String label;
        private final double min;
        private final double max;
        private final java.util.function.DoubleConsumer onChange;

        public DoubleSlider(int x, int y, int w, int h, String label, double min, double max, double initial, java.util.function.DoubleConsumer onChange) {
            super(x, y, w, h, Component.empty(), (initial - min) / (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            updateMessage();
        }

        private double getDoubleValue() {
            double raw = min + this.value * (max - min);
            return Math.round(raw * 10.0) / 10.0;
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(String.format(Locale.US, "%s: %.1f", label, getDoubleValue())));
        }

        @Override
        protected void applyValue() {
            onChange.accept(getDoubleValue());
        }
    }
}