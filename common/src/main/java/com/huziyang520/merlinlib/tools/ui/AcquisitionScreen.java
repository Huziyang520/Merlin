// The enchantment acquisition blacklist editor: four lists, one per source channel.

package com.huziyang520.merlinlib.tools.ui;

import com.huziyang520.merlinlib.api.AcquisitionChannel;
import com.huziyang520.merlinlib.impl.AcquisitionRegistry;
import com.huziyang520.merlinlib.tools.ui.vanilla.PanelLayout;
import com.huziyang520.merlinlib.tools.ui.vanilla.VanillaScreen;
import com.huziyang520.merlinlib.tools.ui.vanilla.VanillaUi;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class AcquisitionScreen extends VanillaScreen {
    private static final int MIN_CONTENT_WIDTH = 240;
    private static final int BUTTON_WIDTH = 40;
    private static final int ROW = VanillaUi.ROW_STEP;
    private static final int HEADER_HEIGHT = 30;
    private final Screen parent;
    private final Map<AcquisitionChannel, List<String>> values = new LinkedHashMap<>();
    private final List<String> labels = new ArrayList<>();
    private final List<Integer> labelYs = new ArrayList<>();
    private final Map<AcquisitionChannel, Integer> headerYs = new EnumMap<>(AcquisitionChannel.class);
    private AcquisitionChannel editing;
    private String draft = "";
    private int hintY;
    private int footerY;

    public AcquisitionScreen(Screen parent) {
        super(Component.translatable("gui.merlinlib.acquisition.title"));
        this.parent = parent;
        for (AcquisitionChannel channel : AcquisitionChannel.values()) {
            List<String> ids = new ArrayList<>();
            for (Identifier id : AcquisitionRegistry.INSTANCE.disabled(channel)) {
                ids.add(id.toString());
            }
            this.values.put(channel, ids);
        }
    }

    @Override
    protected Screen parentScreen() {
        return this.parent;
    }

    @Override
    protected int contentWidth() {
        return MIN_CONTENT_WIDTH;
    }

    private int rowCount(AcquisitionChannel channel) {
        return this.values.get(channel).size() + 1 + (this.editing == channel ? 1 : 0);
    }

    @Override
    protected int contentHeight() {
        int rows = HEADER_HEIGHT + 10;
        for (AcquisitionChannel channel : AcquisitionChannel.values()) {
            rows += ROW * (1 + this.rowCount(channel));
        }
        return rows + 14 + VanillaUi.WIDGET_HEIGHT;
    }

    @Override
    protected void build(PanelLayout layout) {
        this.labels.clear();
        this.labelYs.clear();
        this.headerYs.clear();
        layout.gap(HEADER_HEIGHT);
        int controlX = layout.right() - BUTTON_WIDTH;
        int fieldWidth = layout.contentWidth() - BUTTON_WIDTH - VanillaUi.GAP;
        for (AcquisitionChannel channel : AcquisitionChannel.values()) {
            int headerY = layout.row();
            this.headerYs.put(channel, headerY + 6);
            layout.gap(ROW - VanillaUi.WIDGET_HEIGHT);
            List<String> ids = this.values.get(channel);
            for (int index = 0; index < ids.size(); index++) {
                final int removeIndex = index;
                String id = ids.get(index);
                int y = layout.row();
                this.labels.add(id);
                this.labelYs.add(y + 6);
                Button remove = VanillaUi.button(Component.literal("X"),
                        pressed -> {
                            this.values.get(channel).remove(removeIndex);
                            this.rebuildWidgets();
                        }, controlX, y, BUTTON_WIDTH);
                remove.setTooltip(Tooltip.create(Component.translatable("gui.merlinlib.acquisition.remove", id)));
                this.addRenderableWidget(remove);
                layout.gap(ROW - VanillaUi.WIDGET_HEIGHT);
            }
            if (this.editing == channel) {
                int y = layout.row();
                EditBox box = VanillaUi.field(this.font, layout.left(), y, fieldWidth,
                        Component.translatable("gui.merlinlib.acquisition.field"), this.draft, 128);
                box.setHint(Component.translatable("gui.merlinlib.acquisition.hint"));
                box.setTooltip(Tooltip.create(Component.translatable("gui.merlinlib.acquisition.tooltip")));
                box.setResponder(text -> this.draft = text);
                this.addRenderableWidget(box);
                this.addRenderableWidget(VanillaUi.button(Component.translatable("gui.merlinlib.acquisition.add"),
                        pressed -> this.commitDraft(channel), controlX, y, BUTTON_WIDTH));
                layout.gap(ROW - VanillaUi.WIDGET_HEIGHT);
            }
            int addY = layout.row();
            Button plus = VanillaUi.button(Component.literal("+"), pressed -> {
                this.editing = channel;
                this.draft = "";
                this.rebuildWidgets();
            }, controlX, addY, BUTTON_WIDTH);
            plus.setTooltip(Tooltip.create(Component.translatable("gui.merlinlib.acquisition.tooltip")));
            this.addRenderableWidget(plus);
            layout.gap(ROW - VanillaUi.WIDGET_HEIGHT);
        }
        this.hintY = layout.cursor();
        layout.gap(14);
        this.footerY = layout.row(VanillaUi.WIDGET_HEIGHT);
        int half = layout.sliceWidth(2);
        this.addRenderableWidget(VanillaUi.button(Component.translatable("gui.merlinlib.acquisition.save"),
                pressed -> this.save(), layout.left(), this.footerY, half));
        this.addRenderableWidget(VanillaUi.button(Component.translatable("gui.cancel"),
                pressed -> this.onClose(), layout.sliceX(1, 2), this.footerY, half));
    }

    private void commitDraft(AcquisitionChannel channel) {
        List<String> ids = this.values.get(channel);
        for (String part : this.draft.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            Identifier parsed = Identifier.tryParse(trimmed);
            if (parsed != null && !ids.contains(parsed.toString())) {
                ids.add(parsed.toString());
            }
        }
        this.editing = null;
        this.draft = "";
        this.rebuildWidgets();
    }

    private void save() {
        Map<AcquisitionChannel, Set<Identifier>> result = new EnumMap<>(AcquisitionChannel.class);
        for (AcquisitionChannel channel : AcquisitionChannel.values()) {
            Set<Identifier> ids = new LinkedHashSet<>();
            for (String raw : this.values.get(channel)) {
                Identifier parsed = Identifier.tryParse(raw);
                if (parsed != null) {
                    ids.add(parsed);
                }
            }
            result.put(channel, ids);
        }
        AcquisitionRegistry.save(result);
        this.onClose();
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        PanelLayout layout = layout();
        int left = layout.left();
        int content = layout.contentWidth();
        VanillaUi.text(graphics, this.font, this.title, left, layout.top(), VanillaUi.TEXT, content);
        VanillaUi.separator(graphics, left, layout.right(), layout.top() + 24);
        for (Map.Entry<AcquisitionChannel, Integer> entry : this.headerYs.entrySet()) {
            VanillaUi.text(graphics, this.font,
                    Component.translatable("gui.merlinlib.acquisition.channel." + entry.getKey().key()),
                    left, entry.getValue(), VanillaUi.TEXT, content);
        }
        for (int index = 0; index < this.labels.size(); index++) {
            VanillaUi.text(graphics, this.font, Component.literal(this.labels.get(index)),
                    left, this.labelYs.get(index), VanillaUi.TEXT, content - BUTTON_WIDTH - VanillaUi.GAP);
        }
        VanillaUi.text(graphics, this.font, Component.translatable("gui.merlinlib.acquisition.footer"),
                left, this.hintY, VanillaUi.TEXT_HINT, content);
    }
}