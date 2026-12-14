package net.ramslayer.sreversupermod.block.tower.gui;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.ramslayer.sreversupermod.block.tower.abstracts.TowerModuleBlock;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.text.Texts;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.ramslayer.sreversupermod.block.tower.modules.ProjectorModuleBlock;
import net.ramslayer.sreversupermod.block.tower.power.ProjectorPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPower;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerPowers;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerSettings;
import net.ramslayer.sreversupermod.block.tower.power.utils.TowerTargetFilter;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Settings are always shown, but stay grayed out at their default until a module on the tower unlocks them
public class TowerPowerEditScreen extends Screen {
    // Layout
    private static final int PANEL_WIDTH = 176; // at least, wider for long names
    private static final int SCREEN_EDGE = 10;
    private static final int PANEL_HEIGHT = 200;
    private static final int BACKGROUND_COLOR = 0xE0202020;
    private static final int BORDER_COLOR = 0xFF5A5A5A;
    private static final int TITLE_COLOR = 0xFFFFFF;
    private static final int TEXT_COLOR = 0xA0A0A0;
    private static final int LOCKED_COLOR = 0x606060;
    private static final int ERROR_COLOR = 0xFF5555;
    private static final int MARGIN = 8;
    private static final int TITLE_Y = 6;
    private static final int ACTIVE_Y = 20;
    // Kill credit switch under the Active one, it pushes everything below it down
    private static final int KILL_CREDIT_Y = 44;
    private static final int KILL_CREDIT_ROW_HEIGHT = 24;
    private static final int TARGETING_Y = 46;
    private static final int INPUT_Y = 58;
    private static final int HINT_Y = 82;
    private static final int LIST_TOP = 94;
    private static final int VISIBLE_ENTRIES = 5;
    private static final int ENTRY_HEIGHT = 14;
    private static final int BUTTON_HEIGHT = 20;
    private static final int REMOVE_BUTTON_SIZE = 12;
    private static final int ADD_BUTTON_WIDTH = 30;
    private static final int SPACING = 2;
    // Hovering it lists the modules that unlock the setting
    private static final String INFO_ICON = "ⓘ";
    // Color swatches of powers with several target lists, under the Targeting line
    private static final int SWATCH_Y = 58;
    private static final int SWATCH_SIZE = 12;
    private static final int SWATCH_ROW_HEIGHT = 16;
    private static final int SELECTED_COLOR = 0xFFFFFFFF;
    private static final int SWATCH_BORDER_COLOR = 0xFF000000;
    // Projector page: mode button, then the list of the tower's cartridges, it pushes everything below it down
    private static final int PROJECTOR_Y = 44;
    private static final int CARTRIDGES_LABEL_Y = PROJECTOR_Y + BUTTON_HEIGHT + 4;
    private static final int CARTRIDGE_ROW_HEIGHT = 10;
    private static final int MAX_CARTRIDGES = 4;
    private static final int PROJECTOR_SECTION_HEIGHT = BUTTON_HEIGHT + 4 + 12 + MAX_CARTRIDGES * CARTRIDGE_ROW_HEIGHT + 8;

    private final TowerBaseScreen parent;
    private final TowerBaseScreenHandler handler;
    private final Identifier power;
    private final boolean usesTargets;
    private final boolean usesKillCredit;
    @Nullable
    private final ProjectorPower projector;
    private final Set<EntityType<?>> alwaysExcluded;
    private final boolean targetingUnlocked;
    // Lists by name with their swatch color, empty for powers with one list
    private final Map<String, Integer> colorLists;
    // The target list being edited, the power's id or power/<color>
    private Identifier listKey;
    // Moves everything under the Active switch down to make room for the kill credit switch
    private final int top;
    // Moves the target list down to make room for the kill credit switch and the swatches
    private final int offset;
    private int x;
    private int y;
    private int panelWidth = PANEL_WIDTH;
    private int scroll;
    @Nullable
    private TextFieldWidget input;
    @Nullable
    private Text error;

    public TowerPowerEditScreen(TowerBaseScreen parent, TowerBaseScreenHandler handler, Identifier power) {
        super(TowerBaseScreen.powerName(power));
        this.parent = parent;
        this.handler = handler;
        this.power = power;
        TowerPower towerPower = TowerPowers.get(power);
        this.usesTargets = towerPower != null && towerPower.usesTargets();
        this.usesKillCredit = towerPower != null && towerPower.usesKillCredit();
        this.alwaysExcluded = towerPower != null ? towerPower.getAlwaysExcluded() : Set.of();
        this.targetingUnlocked = TowerSettings.isTargetingUnlocked(handler::isSettingUnlocked);
        this.colorLists = towerPower != null ? towerPower.getColorLists() : Map.of();
        this.listKey = colorLists.isEmpty() ? power : TowerPowers.listKey(power, colorLists.keySet().iterator().next());
        this.projector = towerPower instanceof ProjectorPower projectorPower ? projectorPower : null;
        this.top = (usesKillCredit ? KILL_CREDIT_ROW_HEIGHT : 0) + (projector != null ? PROJECTOR_SECTION_HEIGHT : 0);
        this.offset = top + (colorLists.isEmpty() ? 0 : SWATCH_ROW_HEIGHT);
    }

    // Wide enough for the title and every cartridge line, but never past the screen
    private int fitWidth() {
        int textWidth = textRenderer.getWidth(title);
        if (projector != null) {
            List<String> cartridges = handler.getCartridges();
            for (int i = 0; i < Math.min(MAX_CARTRIDGES, cartridges.size()); i++) {
                textWidth = Math.max(textWidth, textRenderer.getWidth(cartridgeLine(i, cartridges.get(i))));
            }
        }
        return Math.clamp(textWidth + 2 * MARGIN, PANEL_WIDTH, Math.max(PANEL_WIDTH, width - 2 * SCREEN_EDGE));
    }

    private int panelHeight() {
        // Shorter while a projector hides its target list: just Done under the cartridges
        if (usesTargets && !showsTargets()) {
            return top + TARGETING_Y - 2 + BUTTON_HEIGHT + MARGIN;
        }
        return PANEL_HEIGHT + offset;
    }

    @Override
    protected void init() {
        panelWidth = fitWidth();
        x = (width - panelWidth) / 2;
        y = (height - panelHeight()) / 2;
        int fullWidth = panelWidth - 2 * MARGIN;
        addDrawableChild(ButtonWidget.builder(activeText(), button -> {
                    parent.togglePower(handler.getAvailablePowers().indexOf(power), power);
                    button.setMessage(activeText());
                })
                .dimensions(x + MARGIN, y + ACTIVE_Y, fullWidth, BUTTON_HEIGHT)
                .build());
        if (usesKillCredit) {
            initKillCredit(fullWidth);
        }
        if (projector != null) {
            initProjector(fullWidth);
        }
        if (showsTargets()) {
            initTargets(fullWidth);
        }
        addDrawableChild(ButtonWidget.builder(ScreenTexts.DONE, button -> close())
                .dimensions(x + MARGIN, y + panelHeight() - MARGIN - BUTTON_HEIGHT, fullWidth, BUTTON_HEIGHT)
                .build());
    }

    private void initTargets(int fullWidth) {
        int inputWidth = fullWidth - ADD_BUTTON_WIDTH - SPACING;
        String text = input != null ? input.getText() : "";
        input = new TextFieldWidget(textRenderer, x + MARGIN, y + INPUT_Y + offset, inputWidth, BUTTON_HEIGHT,
                Text.translatable("container.sreversupermod.tower_power.input"));
        input.setMaxLength(64);
        input.setText(text);
        input.setEditable(targetingUnlocked);
        input.active = targetingUnlocked;
        addDrawableChild(input);
        ButtonWidget add = addDrawableChild(ButtonWidget.builder(Text.translatable("container.sreversupermod.tower_power.add"), button -> addEntry())
                .dimensions(x + MARGIN + inputWidth + SPACING, y + INPUT_Y + offset, ADD_BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());
        add.active = targetingUnlocked;

        List<String> entries = handler.getTargetFilter(listKey).entries();
        scroll = MathHelper.clamp(scroll, 0, Math.max(0, entries.size() - VISIBLE_ENTRIES));
        for (int i = 0; i < Math.min(VISIBLE_ENTRIES, entries.size() - scroll); i++) {
            String entry = entries.get(scroll + i);
            ButtonWidget remove = addDrawableChild(ButtonWidget.builder(Text.literal("x"), button -> removeEntry(entry))
                    .dimensions(x + panelWidth - MARGIN - REMOVE_BUTTON_SIZE, y + LIST_TOP + offset + i * ENTRY_HEIGHT, REMOVE_BUTTON_SIZE, REMOVE_BUTTON_SIZE)
                    .build());
            remove.active = targetingUnlocked;
        }
        if (targetingUnlocked) {
            setInitialFocus(input);
        }
    }

    private void initProjector(int fullWidth) {
        ProjectorPower.Tier tier = projector.getTier();
        ButtonWidget button = addDrawableChild(ButtonWidget.builder(projectorModeText(), b -> {
                    handler.setProjectorModeLocally(tier.nextMode(handler.getProjectorMode()));
                    client.interactionManager.clickButton(handler.syncId, TowerBaseScreenHandler.PROJECTOR_MODE_BUTTON);
                    // Rebuilt so the target list shows or hides with the Targeting mode
                    clearAndInit();
                })
                .dimensions(x + MARGIN, y + PROJECTOR_Y, fullWidth, BUTTON_HEIGHT)
                .build());
        List<Text> modes = Arrays.stream(ProjectorModuleBlock.Mode.values()).filter(tier::hasMode).map(ProjectorModuleBlock.Mode::getName).toList();
        button.setTooltip(Tooltip.of(Text.translatable("tooltip.sreversupermod.projector.modes", Texts.join(modes, Text.literal(", ")))));
    }

    // A projector keeps its target list, but only shows it in the Targeting mode
    private boolean showsTargets() {
        return usesTargets && (projector == null
                || projector.getTier().effectiveMode(handler.getProjectorMode()) == ProjectorModuleBlock.Mode.TARGETING);
    }

    private Text projectorModeText() {
        return Text.translatable("container.sreversupermod.tower_power.projector_mode",
                projector.getTier().effectiveMode(handler.getProjectorMode()).getName());
    }

    private static Text cartridgeLine(int i, String entry) {
        if (entry.isEmpty()) {
            return Text.translatable("container.sreversupermod.tower_power.cartridge_empty", i + 1);
        } else if (entry.startsWith("?")) {
            return Text.translatable("container.sreversupermod.tower_power.cartridge_unfinished", i + 1, entry.substring(1));
        } else if (entry.startsWith("!")) {
            return Text.translatable("container.sreversupermod.tower_power.cartridge_boss", i + 1, entry.substring(1));
        }
        return Text.translatable("container.sreversupermod.tower_power.cartridge", i + 1, entry);
    }

    // The tower's cartridges, bottom to top: the mob id, or empty
    private void renderCartridges(DrawContext context) {
        List<String> cartridges = handler.getCartridges();
        context.drawText(textRenderer, Text.translatable("container.sreversupermod.tower_power.cartridges", cartridges.size(), MAX_CARTRIDGES),
                x + MARGIN, y + CARTRIDGES_LABEL_Y, TEXT_COLOR, false);
        if (cartridges.isEmpty()) {
            context.drawText(textRenderer, Text.translatable("container.sreversupermod.tower_power.no_cartridges"),
                    x + MARGIN, y + CARTRIDGES_LABEL_Y + 12, LOCKED_COLOR, false);
            return;
        }
        int width = panelWidth - 2 * MARGIN;
        for (int i = 0; i < Math.min(MAX_CARTRIDGES, cartridges.size()); i++) {
            String entry = cartridges.get(i);
            Text line = cartridgeLine(i, entry);
            int color = entry.isEmpty() ? LOCKED_COLOR : entry.startsWith("?") ? TEXT_COLOR : entry.startsWith("!") ? ERROR_COLOR : TITLE_COLOR;
            int rowY = y + CARTRIDGES_LABEL_Y + 12 + i * CARTRIDGE_ROW_HEIGHT;
            context.drawText(textRenderer, textRenderer.trimToWidth(line.getString(), width), x + MARGIN, rowY, color, false);
            // Each cartridge runs on its own, a white bar under it shrinks as its wave cooldown runs out
            float left = handler.getCartridgeCooldownLeft(i);
            if (left > 0) {
                int barY = rowY + textRenderer.fontHeight;
                context.fill(x + MARGIN, barY, x + MARGIN + Math.max(1, Math.round(width * left)), barY + 1, 0xFFFFFFFF);
            }
        }
    }

    // Grayed out at off until a Kill Credit Module is on the tower
    private void initKillCredit(int fullWidth) {
        boolean unlocked = handler.isSettingUnlocked(TowerSettings.KILL_CREDIT);
        ButtonWidget button = addDrawableChild(ButtonWidget.builder(killCreditText(), b -> {
                    handler.setKillCreditLocally(power, !handler.isKillCreditOn(power));
                    client.interactionManager.clickButton(handler.syncId,
                            TowerBaseScreenHandler.killCreditButton(handler.getAvailablePowers().indexOf(power)));
                    b.setMessage(killCreditText());
                })
                .dimensions(x + MARGIN, y + KILL_CREDIT_Y, fullWidth, BUTTON_HEIGHT)
                .build());
        button.active = unlocked;
        // Only says why it's grayed out, no tooltip once the module is there
        if (!unlocked) {
            button.setTooltip(Tooltip.of(Text.translatable("container.sreversupermod.tower_power.kill_credit.locked")));
        }
    }

    private Text killCreditText() {
        boolean on = handler.isKillCreditOn(power);
        return Text.translatable("container.sreversupermod.tower_power.kill_credit",
                Text.literal(on ? "ON" : "OFF").formatted(on ? Formatting.GREEN : Formatting.RED));
    }

    private Text activeText() {
        boolean selected = handler.isSelected(power);
        return Text.translatable("container.sreversupermod.tower_power.active",
                Text.literal(selected ? "ON" : "OFF").formatted(selected ? Formatting.GREEN : Formatting.RED));
    }

    private void addEntry() {
        if (!targetingUnlocked || input == null || input.getText().isBlank()) {
            return;
        }
        List<String> entries = new ArrayList<>(handler.getTargetFilter(listKey).entries());
        String entry = TowerTargetFilter.normalize(input.getText());
        if (entry == null) {
            error = Text.translatable(TowerTargetFilter.isUntargetableMob(input.getText())
                    ? "container.sreversupermod.tower_power.not_living" : "container.sreversupermod.tower_power.invalid");
        } else if (!TowerTargetFilter.isAllowed(entry, handler::isSettingUnlocked, TowerPowers.defaultTargets(listKey))) {
            error = Text.translatable("container.sreversupermod.tower_power.needs_module",
                    Text.translatable(TowerSettings.translationKey(missingSetting(entry))));
        } else if (TowerTargetFilter.namesAny(entry, alwaysExcluded)) {
            error = Text.translatable("container.sreversupermod.tower_power.not_living");
        } else if (entries.contains(entry)) {
            error = Text.translatable("container.sreversupermod.tower_power.duplicate");
        } else if (entries.contains(TowerTargetFilter.opposite(entry))) {
            // x and !x cancel out
            error = null;
            input.setText("");
            entries.set(entries.indexOf(TowerTargetFilter.opposite(entry)), entry);
            send(new TowerTargetFilter(entries));
        } else if (entries.size() >= TowerTargetFilter.MAX_ENTRIES) {
            error = Text.translatable("container.sreversupermod.tower_power.full");
        } else {
            error = null;
            input.setText("");
            entries.add(entry);
            send(new TowerTargetFilter(entries));
        }
    }

    private Identifier missingSetting(String entry) {
        Identifier setting = TowerTargetFilter.requiredSetting(entry);
        return setting != null && !handler.isSettingUnlocked(setting) ? setting : TowerSettings.NEGATION;
    }

    private Text hintText() {
        List<String> parts = new ArrayList<>();
        if (handler.isSettingUnlocked(TowerSettings.ENTITY_TARGETING)) {
            parts.add("mob");
        }
        if (handler.isSettingUnlocked(TowerSettings.TAG_TARGETING)) {
            parts.add("#tag");
        }
        if (handler.isSettingUnlocked(TowerSettings.NAME_TARGETING)) {
            parts.add("@name");
        }
        parts.add(TowerTargetFilter.ALL);
        parts.add(TowerTargetFilter.OWNER);
        parts.add(TowerTargetFilter.ATTACKER);
        if (handler.isSettingUnlocked(TowerSettings.NEGATION)) {
            parts.add("!not");
        }
        return Text.literal(String.join(", ", parts));
    }

    private void removeEntry(String entry) {
        if (!targetingUnlocked) {
            return;
        }
        List<String> entries = new ArrayList<>(handler.getTargetFilter(listKey).entries());
        entries.remove(entry);
        send(new TowerTargetFilter(entries));
    }


    private void send(TowerTargetFilter filter) {
        handler.setTargetFilterLocally(listKey, filter);
        ClientPlayNetworking.send(new TowerTargetFilterPayload(listKey, filter));
        clearAndInit();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (input != null && input.isFocused() && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            addEntry();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (showsTargets() && verticalAmount != 0) {
            scroll -= (int) Math.signum(verticalAmount);
            clearAndInit();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        context.fill(x, y, x + panelWidth, y + panelHeight(), BACKGROUND_COLOR);
        context.drawBorder(x, y, panelWidth, panelHeight(), BORDER_COLOR);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawText(textRenderer, title, x + MARGIN, y + TITLE_Y, TITLE_COLOR, false);
        if (projector != null) {
            renderCartridges(context);
        }
        if (!showsTargets()) {
            if (usesTargets) {
                return;
            }
            context.drawText(textRenderer, Text.translatable("container.sreversupermod.tower_power.no_settings"),
                    x + MARGIN, y + top + TARGETING_Y, TEXT_COLOR, false);
            return;
        }
        renderTargeting(context, mouseX, mouseY);
    }

    private void renderTargeting(DrawContext context, int mouseX, int mouseY) {
        context.drawText(textRenderer, Text.translatable("container.sreversupermod.tower_power.targeting"),
                x + MARGIN, y + top + TARGETING_Y, targetingUnlocked ? TEXT_COLOR : LOCKED_COLOR, false);
        int iconWidth = textRenderer.getWidth(INFO_ICON);
        int iconX = x + panelWidth - MARGIN - iconWidth;
        int iconY = y + top + TARGETING_Y;
        context.drawText(textRenderer, INFO_ICON, iconX, iconY, targetingUnlocked ? TITLE_COLOR : ERROR_COLOR, false);
        if (!targetingUnlocked) {
            Text noModule = Text.translatable("container.sreversupermod.tower_power.no_module");
            context.drawText(textRenderer, noModule, iconX - SPACING - textRenderer.getWidth(noModule), iconY, ERROR_COLOR, false);
        }

        renderSwatches(context, mouseX, mouseY);
        if (targetingUnlocked) {
            if (error != null) {
                context.drawText(textRenderer, error, x + MARGIN, y + HINT_Y + offset, ERROR_COLOR, false);
            } else {
                // Too long for the panel with every module on, cut off with ... and shown whole on hover
                Text hint = hintText();
                int hintWidth = panelWidth - 2 * MARGIN;
                int hintY = y + HINT_Y + offset;
                if (textRenderer.getWidth(hint) > hintWidth) {
                    String cut = textRenderer.trimToWidth(hint.getString(), hintWidth - textRenderer.getWidth("...")) + "...";
                    context.drawText(textRenderer, cut, x + MARGIN, hintY, TEXT_COLOR, false);
                    if (mouseX >= x + MARGIN && mouseX < x + MARGIN + hintWidth && mouseY >= hintY - 1 && mouseY < hintY + textRenderer.fontHeight) {
                        context.drawTooltip(textRenderer, hint, mouseX, mouseY);
                    }
                } else {
                    context.drawText(textRenderer, hint, x + MARGIN, hintY, TEXT_COLOR, false);
                }
            }
        }
        List<String> entries = handler.getTargetFilter(listKey).entries();
        if (entries.stream().noneMatch(entry -> !entry.startsWith("!"))) {
            context.drawText(textRenderer, Text.translatable("container.sreversupermod.tower_power.no_targets"),
                    x + MARGIN, y + LIST_TOP + offset + Math.min(VISIBLE_ENTRIES, entries.size()) * ENTRY_HEIGHT + 2,
                    targetingUnlocked ? TEXT_COLOR : LOCKED_COLOR, false);
        }
        int textWidth = panelWidth - 2 * MARGIN - REMOVE_BUTTON_SIZE - SPACING;
        for (int i = 0; i < Math.min(VISIBLE_ENTRIES, entries.size() - scroll); i++) {
            String entry = entries.get(scroll + i);
            int color = !targetingUnlocked ? LOCKED_COLOR : entry.startsWith("!") ? ERROR_COLOR : TITLE_COLOR;
            context.drawText(textRenderer, textRenderer.trimToWidth(entry, textWidth),
                    x + MARGIN, y + LIST_TOP + offset + i * ENTRY_HEIGHT + 2, color, false);
        }

        if (mouseX >= iconX && mouseX < iconX + iconWidth && mouseY >= iconY - 1 && mouseY < iconY + textRenderer.fontHeight) {
            context.drawTooltip(textRenderer, moduleTooltip(TowerSettings.ALL_TARGETING), mouseX, mouseY);
        }
    }

    private void renderSwatches(DrawContext context, int mouseX, int mouseY) {
        int i = 0;
        for (Map.Entry<String, Integer> list : colorLists.entrySet()) {
            int swatchX = swatchX(i++);
            int swatchY = y + top + SWATCH_Y;
            boolean selected = TowerPowers.listKey(power, list.getKey()).equals(listKey);
            context.fill(swatchX, swatchY, swatchX + SWATCH_SIZE, swatchY + SWATCH_SIZE, selected ? SELECTED_COLOR : SWATCH_BORDER_COLOR);
            context.fill(swatchX + 1, swatchY + 1, swatchX + SWATCH_SIZE - 1, swatchY + SWATCH_SIZE - 1, 0xFF000000 | list.getValue());
            if (isOver(mouseX, mouseY, swatchX, swatchY)) {
                int count = handler.getTargetFilter(TowerPowers.listKey(power, list.getKey())).entries().size();
                context.drawTooltip(textRenderer, List.of(Text.translatable("color.minecraft." + list.getKey()),
                        Text.translatable("container.sreversupermod.tower_power.color_entries", count).formatted(Formatting.GRAY)), mouseX, mouseY);
            }
        }
    }

    private int swatchX(int index) {
        return x + MARGIN + index * (SWATCH_SIZE + SPACING * 2);
    }

    private boolean isOver(double mouseX, double mouseY, int swatchX, int swatchY) {
        return mouseX >= swatchX && mouseX < swatchX + SWATCH_SIZE && mouseY >= swatchY && mouseY < swatchY + SWATCH_SIZE;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int i = 0;
        for (String list : colorLists.keySet()) {
            if (isOver(mouseX, mouseY, swatchX(i++), y + top + SWATCH_Y)) {
                listKey = TowerPowers.listKey(power, list);
                scroll = 0;
                error = null;
                clearAndInit();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private List<Text> moduleTooltip(Set<Identifier> settings) {
        List<Text> lines = new ArrayList<>();
        lines.add(Text.translatable("container.sreversupermod.tower_power.compatible_modules"));
        for (Block block : Registries.BLOCK) {
            if (block instanceof TowerModuleBlock module && module.getDefinition().unlocksSettings().stream().anyMatch(settings::contains)) {
                lines.add(module.getName().copy().formatted(handler.hasModule(module.getId()) ? Formatting.WHITE : Formatting.DARK_GRAY));
            }
        }
        return lines;
    }

    @Override
    public void close() {
        client.setScreen(parent);
        parent.refresh();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
