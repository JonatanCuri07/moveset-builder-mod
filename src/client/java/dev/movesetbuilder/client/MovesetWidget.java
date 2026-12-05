package dev.movesetbuilder.client;

import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.pokemon.Pokemon;
import dev.movesetbuilder.MovesetBuilder;
import dev.movesetbuilder.Recommendations;
import dev.movesetbuilder.Recommendations.Change;
import dev.movesetbuilder.Recommendations.Role;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class MovesetWidget extends AbstractContainerWidget {
    private static final int WIDTH = 134;
    private static final int HEIGHT = 148;
    private static final int TEXT = 0xfff0eee8;
    private static final int FADED = 0xffb7bbc0;
    private static final int READY = 0xffbbe685;
    private static final int INFO = 0xffe8ca91;
    private final Minecraft minecraft = Minecraft.getInstance();
    private final Pokemon pokemon;
    private final boolean editable;
    private final Consumer<Role> rememberRole;
    private final List<Button> controls = new ArrayList<>();
    private final Button apply;
    private Role role;
    private Set<MoveTemplate> known = Set.of();
    private List<MoveTemplate> activeMoves = List.of();
    private List<MoveTemplate> recommendations = List.of();
    private List<Change> changes = List.of();
    private boolean initialized;

    public MovesetWidget(int x, int y, Pokemon pokemon, boolean editable, Role role, Consumer<Role> rememberRole) {
        super(x, y, WIDTH, HEIGHT, label("title"));
        this.pokemon = pokemon;
        this.editable = editable;
        this.role = role;
        this.rememberRole = rememberRole;
        for (Role option : Role.values()) {
            int column = option.ordinal() % 2;
            int row = option.ordinal() / 2;
            controls.add(new PanelButton(x + 5 + 63 * column, y + 18 + 15 * row, 61, 13,
                    Component.translatable(option.key()), () -> this.role == option, button -> {
                        this.role = option;
                        this.rememberRole.accept(option);
                        refresh();
                    }));
        }
        apply = new PanelButton(x + 5, y + 129, 124, 14, label("apply"), () -> false,
                button -> {
                    if (canApply() && !changes.isEmpty()) {
                        ClientPlayNetworking.send(new MovesetBuilder.Apply(pokemon.getUuid(), this.role));
                    }
                });
        controls.add(apply);
        refreshIfChanged();
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return controls;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        if (getFocused() instanceof Button button) {
            button.updateNarration(output);
        } else {
            defaultButtonNarrationText(output);
        }
    }

    private void refreshIfChanged() {
        List<MoveTemplate> active = pokemon.getMoveSet().getMoveTemplates();
        Set<MoveTemplate> learned = new HashSet<>(active);
        learned.addAll(Recommendations.benched(pokemon));
        if (!initialized || !known.equals(learned) || !activeMoves.equals(active)) {
            initialized = true;
            known = learned;
            activeMoves = List.copyOf(active);
            refresh();
        }
    }

    private void refresh() {
        recommendations = Recommendations.recommend(pokemon, role);
        changes = Recommendations.plan(pokemon, recommendations);
    }

    private boolean canApply() {
        return editable && ClientPlayNetworking.canSend(MovesetBuilder.Apply.TYPE)
                && minecraft.player != null && CobblemonClient.INSTANCE.getBattle() == null;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        refreshIfChanged();
        int x = getX();
        int y = getY();
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xff55575a);
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, 0xff37393a);
        graphics.fill(x + 4, y + 4, x + WIDTH - 4, y + 15, 0xff262829);
        graphics.fill(x + 4, y + 4, x + 6, y + 15, READY);
        draw(graphics, label("title"), x + 9, y + 5, 113, TEXT);

        if (recommendations.isEmpty()) {
            Component empty = label(role == Role.CAPTURE ? "empty.capture" : "empty.moves");
            graphics.drawWordWrap(minecraft.font, empty, x + 9, y + 62, 114, FADED);
        }
        for (int slot = 0; slot < recommendations.size(); slot++) {
            int top = y + 51 + slot * 17;
            graphics.fill(x + 5, top, x + 129, top + 15, 0xff282a2b);
            MoveTemplate move = recommendations.get(slot);
            boolean equipped = activeMoves.contains(move);
            boolean learned = known.contains(move);
            Component state = label(equipped ? "active" : learned ? "ready" : "info");
            int stateWidth = minecraft.font.width(state);
            boolean hovered = mouseX >= x + 5 && mouseX < x + 129 && mouseY >= top && mouseY < top + 15;
            if (hovered) {
                graphics.fill(x + 5, top, x + 129, top + 15, 0xff464a4b);
                moveTooltip(move, state, learned);
            }
            graphics.fill(x + 5, top, x + 8, top + 15, 0xff000000 | move.getElementalType().getPrimaryColor());
            draw(graphics, move.getDisplayName(), x + 12, top + 4, 110 - stateWidth, learned ? TEXT : FADED);
            graphics.drawString(minecraft.font, state, x + 126 - stateWidth, top + 4,
                    equipped ? FADED : learned ? READY : INFO, false);
        }

        apply.active = canApply() && !changes.isEmpty();
        apply.setMessage(label(apply.active ? "apply" : changes.isEmpty() ? "no_changes" : "read_only"));
        for (Button control : controls) {
            control.render(graphics, mouseX, mouseY, partialTick);
        }
        if (apply.isMouseOver(mouseX, mouseY) && apply.active) {
            List<Component> preview = changes.stream().<Component>map(change -> change.outgoing() == null
                    ? label("add", change.incoming().getDisplayName())
                    : label("replace", change.outgoing().getDisplayName(), change.incoming().getDisplayName())).toList();
            tooltip(preview);
        }
    }

    private void moveTooltip(MoveTemplate move, Component state, boolean learned) {
        List<Component> lines = new ArrayList<>();
        lines.add(move.getDisplayName());
        lines.add(label("move_details", move.getElementalType().getDisplayName(),
                move.getPower() > 0 ? Integer.toString((int) move.getPower()) : "–", move.getPp())
                .withStyle(ChatFormatting.GRAY));
        lines.add(move.getDescription());
        lines.add(learned ? state : Recommendations.source(pokemon, move).copy().withStyle(ChatFormatting.GOLD));
        tooltip(lines);
    }

    private void tooltip(List<Component> components) {
        if (minecraft.screen == null) return;
        List<FormattedCharSequence> lines = components.stream()
                .flatMap(line -> minecraft.font.split(line, 170).stream()).toList();
        minecraft.screen.setTooltipForNextRenderPass(lines);
    }

    private void draw(GuiGraphics graphics, Component component, int x, int y, int maxWidth, int color) {
        Font font = minecraft.font;
        String text = component.getString();
        if (font.width(text) > maxWidth) {
            text = font.plainSubstrByWidth(text, maxWidth - font.width("…")) + "…";
        }
        graphics.drawString(font, text, x, y, color, false);
    }

    private static MutableComponent label(String suffix, Object... arguments) {
        return Component.translatable("moveset_builder." + suffix, arguments);
    }

    private final class PanelButton extends Button {
        private final BooleanSupplier selected;

        private PanelButton(int x, int y, int width, int height, Component text,
                            BooleanSupplier selected, OnPress onPress) {
            super(x, y, width, height, text, onPress, DEFAULT_NARRATION);
            this.selected = selected;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean chosen = selected.getAsBoolean();
            int x = getX();
            int y = getY();
            graphics.fill(x, y, x + width, y + height, chosen ? 0xff829266 : 0xff66696a);
            int fill = chosen ? 0xff424c35 : active && isHoveredOrFocused() ? 0xff535b5c : 0xff303233;
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, fill);
            if (chosen) graphics.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, READY);
            Font font = minecraft.font;
            int labelX = x + Math.max(3, (width - font.width(getMessage())) / 2);
            draw(graphics, getMessage(), labelX, y + (height - 8) / 2, width - 6,
                    active ? chosen || this == apply ? READY : TEXT : FADED);
        }
    }
}
