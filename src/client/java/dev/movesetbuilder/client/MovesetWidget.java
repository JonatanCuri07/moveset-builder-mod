package dev.movesetbuilder.client;

import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.gui.TypeIcon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import dev.movesetbuilder.MovesetBuilder;
import dev.movesetbuilder.Recommendations;
import dev.movesetbuilder.Recommendations.Change;
import dev.movesetbuilder.Recommendations.Mode;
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
import net.minecraft.util.FastColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class MovesetWidget extends AbstractContainerWidget {
    private static final int WIDTH = 134;
    private static final int HEIGHT = 148;
    private static final int VIEW_TOP = 33;
    private static final int VIEW_HEIGHT = 110;
    private static final int CARD_WIDTH = 119;
    private static final int CARD_HEIGHT = 79;
    private static final int CARD_STEP = 83;
    private static final int TILE_WIDTH = 54;
    private static final int TILE_HEIGHT = 23;
    private static final int MOVE_NAME_WIDTH = TILE_WIDTH - 6;
    private static final float MOVE_NAME_SCALE = 0.8f;
    private static final float MIN_MOVE_NAME_SCALE = 0.66f;
    private static final int SCROLLBAR_X = 125;
    private static final int THUMB_HEIGHT = VIEW_HEIGHT * VIEW_HEIGHT / (CARD_STEP * 3 + CARD_HEIGHT);
    private static final int MAX_SCROLL = CARD_STEP * 3 + CARD_HEIGHT - VIEW_HEIGHT;
    private static final int TEXT = 0xfffff8ee;
    private static final int FADED = 0xffb7bbc0;
    private static final int READY = 0xffc5eead;
    private static final int INFO = 0xffffda99;

    private final Minecraft minecraft = Minecraft.getInstance();
    private final Pokemon pokemon;
    private final boolean editable;
    private final Set<Role> typicalRoles;
    private final List<PanelButton> modeButtons = new ArrayList<>();
    private final List<GuiEventListener> controls = new ArrayList<>();
    private final List<RoleCard> cards = new ArrayList<>();
    private Mode mode;
    private Set<MoveTemplate> known = Set.of();
    private List<MoveTemplate> activeMoves = List.of();
    private double scroll;
    private boolean scrolling;
    private boolean initialized;

    public MovesetWidget(int x, int y, Pokemon pokemon, boolean editable, Mode mode, Consumer<Mode> rememberMode) {
        super(x, y, WIDTH, HEIGHT, label("title"));
        this.pokemon = pokemon;
        this.editable = editable;
        this.typicalRoles = Recommendations.typicalRoles(pokemon);
        this.mode = mode;
        for (Mode option : Mode.values()) {
            boolean recommended = option == Mode.RECOMMENDED;
            PanelButton button = new PanelButton(x + (recommended ? 5 : 80), y + 16, recommended ? 73 : 49, 13,
                    Component.translatable(option.key()), 0xffa7c37f, control -> {
                        this.mode = option;
                        rememberMode.accept(option);
                        refresh();
                    });
            modeButtons.add(button);
            controls.add(button);
        }

        List<Role> roles = new ArrayList<>(List.of(Role.values()));
        Role suggested = Recommendations.defaultRole(pokemon, typicalRoles);
        roles.remove(suggested);
        roles.addFirst(suggested);
        roles.forEach(role -> cards.add(new RoleCard(role)));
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

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (!isMouseOver(mouseX, mouseY) || vertical == 0) return false;
        setScroll(scroll - vertical * 24);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && contains(mouseX, mouseY, getX() + SCROLLBAR_X, viewportTop(), 8, VIEW_HEIGHT)) {
            scrolling = true;
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (scrolling && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (scrolling && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            scrolling = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) {
            setScroll(scroll + (key == GLFW.GLFW_KEY_PAGE_UP ? -CARD_STEP : CARD_STEP));
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    private int viewportTop() {
        return getY() + VIEW_TOP;
    }

    private void scrollToMouse(double mouseY) {
        setScroll((mouseY - viewportTop() - THUMB_HEIGHT * 0.5) * MAX_SCROLL / (VIEW_HEIGHT - THUMB_HEIGHT));
    }

    private void setScroll(double value) {
        scroll = Mth.clamp(value, 0, MAX_SCROLL);
        positionCards();
    }

    private void positionCards() {
        int viewport = viewportTop();
        for (int index = 0; index < cards.size(); index++) {
            RoleCard card = cards.get(index);
            card.y = viewport + index * CARD_STEP - (int) scroll;
            int buttonY = card.y + 63;
            card.apply.setY(buttonY);
            card.apply.visible = buttonY >= viewport && buttonY + card.apply.getHeight() <= viewport + VIEW_HEIGHT;
            if (!card.apply.visible && getFocused() == card.apply) setFocused(null);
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
        for (RoleCard card : cards) {
            card.moves = Recommendations.recommend(pokemon, card.role, mode);
            card.changes = Recommendations.plan(pokemon, card.moves);
        }
        positionCards();
    }

    private boolean canApply() {
        return editable && ClientPlayNetworking.canSend(MovesetBuilder.Apply.TYPE)
                && minecraft.player != null && CobblemonClient.INSTANCE.getBattle() == null;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        refreshIfChanged();
        int x = getX();
        int y = getY();
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xff61646a);
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, 0xff343639);
        graphics.fill(x + 4, y + 3, x + 130, y + 14, 0xff25272b);
        graphics.fill(x + 4, y + 3, x + 6, y + 14, READY);
        drawLine(graphics, label("title"), x + 9, y + 4, 117, TEXT, 1, false);
        for (Mode option : Mode.values()) {
            PanelButton button = modeButtons.get(option.ordinal());
            button.selected = mode == option;
            button.render(graphics, mouseX, mouseY, delta);
        }

        int viewport = viewportTop();
        boolean mouseInCards = contains(mouseX, mouseY, x + 4, viewport, CARD_WIDTH, VIEW_HEIGHT);
        graphics.fill(x + 3, viewport - 1, x + 124, viewport + VIEW_HEIGHT + 1, 0xff232529);
        graphics.enableScissor(x + 4, viewport, x + 4 + CARD_WIDTH, viewport + VIEW_HEIGHT);
        try {
            for (RoleCard card : cards) {
                if (card.y < viewport + VIEW_HEIGHT && card.y + CARD_HEIGHT > viewport) {
                    renderCard(graphics, card, mouseX, mouseY, mouseInCards);
                }
            }
        } finally {
            graphics.disableScissor();
        }
        int thumb = viewport + (int) Math.round(scroll * (VIEW_HEIGHT - THUMB_HEIGHT) / MAX_SCROLL);
        graphics.fill(x + 126, viewport, x + 132, viewport + VIEW_HEIGHT, 0xff232529);
        graphics.fill(x + 127, thumb, x + 131, thumb + THUMB_HEIGHT, 0xffa0a5ad);
        graphics.fill(x + 127, thumb, x + 131, thumb + 1, 0xffe0e2e5);
    }

    private void renderCard(GuiGraphics graphics, RoleCard card, int mouseX, int mouseY, boolean mouseInCards) {
        int x = getX() + 4;
        int y = card.y;
        int accent = card.accent;
        graphics.fill(x, y, x + CARD_WIDTH, y + CARD_HEIGHT, shade(accent, 0.35f));
        graphics.fill(x + 1, y + 1, x + CARD_WIDTH - 1, y + CARD_HEIGHT - 1, 0xff2c2e34);
        graphics.fill(x + 1, y + 1, x + CARD_WIDTH - 1, y + 13, shade(accent, 0.36f));
        graphics.fill(x + 1, y + 1, x + 3, y + 13, accent);
        drawLine(graphics, Component.translatable(card.role.key()), x + 6, y + 3, 48, TEXT, 0.93f, false);
        if (card.role != Role.CAPTURE) {
            boolean typical = typicalRoles.contains(card.role);
            drawLine(graphics, label(typical ? "role.good_fit" : "role.uncommon"), x + 55, y + 4, 60,
                    typical ? READY : INFO, 0.76f, true);
            if (mouseInCards && contains(mouseX, mouseY, x + 1, y + 1, CARD_WIDTH - 2, 12)) {
                MutableComponent roles = Component.empty();
                for (Role typicalRole : typicalRoles) {
                    if (!roles.getSiblings().isEmpty()) roles.append(", ");
                    roles.append(Component.translatable(typicalRole.key()));
                }
                tooltip(List.of(label("role.suggested", roles)));
            }
        }

        if (card.moves.isEmpty()) {
            graphics.drawWordWrap(minecraft.font, label(card.role == Role.CAPTURE ? "empty.capture" : "empty.moves"),
                    x + 7, y + 23, CARD_WIDTH - 14, FADED);
        } else {
            for (int slot = 0; slot < 4; slot++) {
                int left = x + 4 + slot % 2 * (TILE_WIDTH + 3);
                int top = y + 15 + slot / 2 * (TILE_HEIGHT + 1);
                if (slot < card.moves.size()) {
                    renderTile(graphics, card.moves.get(slot), left, top,
                            mouseInCards && contains(mouseX, mouseY, left, top, TILE_WIDTH, TILE_HEIGHT));
                } else {
                    graphics.fill(left, top, left + TILE_WIDTH, top + TILE_HEIGHT, 0xff25272c);
                    graphics.fill(left + 24, top + 11, left + 30, top + 12, 0xff484c54);
                }
            }
        }

        card.apply.active = canApply() && !card.changes.isEmpty();
        card.apply.setMessage(label(card.apply.active ? "apply" : card.changes.isEmpty() ? "no_changes" : "read_only"));
        boolean hovered = mouseInCards && card.apply.visible && card.apply.isMouseOver(mouseX, mouseY);
        // Clip partially visible footers while keeping their hitboxes inactive.
        card.apply.renderFace(graphics, hovered || card.apply.isFocused());
        if (hovered && card.apply.active) {
            List<Component> preview = card.changes.stream().<Component>map(change -> change.outgoing() == null
                    ? label("add", change.incoming().getDisplayName())
                    : label("replace", change.outgoing().getDisplayName(), change.incoming().getDisplayName())).toList();
            tooltip(preview);
        }
    }

    private void renderTile(GuiGraphics graphics, MoveTemplate move, int x, int y, boolean hovered) {
        int accent = 0xff000000 | move.getElementalType().getPrimaryColor();
        graphics.fill(x, y, x + TILE_WIDTH, y + TILE_HEIGHT, 0xff1b1d23);
        graphics.fill(x + 1, y + 1, x + TILE_WIDTH - 1, y + TILE_HEIGHT - 1, shade(accent, hovered ? 0.68f : 0.50f));
        graphics.fill(x + 1, y + 1, x + TILE_WIDTH - 1, y + 2, accent);
        graphics.fill(x + 1, y + 15, x + TILE_WIDTH - 1, y + TILE_HEIGHT - 1, shade(accent, 0.23f));
        drawMoveName(graphics, move.getDisplayName(), x + 3, y + 3);
        graphics.flush();
        new TypeIcon(x + 3, y + 14, move.getElementalType(), null, false, true, 0, 0, 1).render(graphics);
        boolean equipped = activeMoves.contains(move);
        boolean learned = known.contains(move);
        Component state = label(equipped ? "active" : learned ? "ready" : "info");
        drawLine(graphics, state, x + 14, y + 15, TILE_WIDTH - 18, equipped ? TEXT : learned ? READY : INFO, 0.77f, true);
        if (hovered) moveTooltip(move, state, learned);
    }

    private void drawMoveName(GuiGraphics graphics, Component name, int x, int y) {
        Font font = minecraft.font;
        String title = name.getString();
        String firstLine = title;
        String secondLine = "";
        int longestLine = font.width(title);
        if (longestLine * MOVE_NAME_SCALE > MOVE_NAME_WIDTH) {
            // Only consider word boundaries and choose the split with the most room for both lines.
            for (int index = 1; index < title.length() - 1; index++) {
                if (!Character.isWhitespace(title.charAt(index))) continue;
                String first = title.substring(0, index).stripTrailing();
                String second = title.substring(index + 1).stripLeading();
                if (first.isEmpty() || second.isEmpty()) continue;
                int width = Math.max(font.width(first), font.width(second));
                if (width < longestLine) {
                    firstLine = first;
                    secondLine = second;
                    longestLine = width;
                }
            }
        }
        float scale = longestLine == 0 ? MOVE_NAME_SCALE
                : Mth.clamp((float) MOVE_NAME_WIDTH / longestLine, MIN_MOVE_NAME_SCALE, MOVE_NAME_SCALE);
        int availableWidth = (int) (MOVE_NAME_WIDTH / scale + 0.001f);
        graphics.pose().pushPose();
        graphics.pose().translate(x, secondLine.isEmpty() ? y + 2 : y - 1, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, fitMoveNameLine(font, firstLine, availableWidth), 0, 0, TEXT, true);
        if (!secondLine.isEmpty()) {
            graphics.drawString(font, fitMoveNameLine(font, secondLine, availableWidth), 0, 8, TEXT, true);
        }
        graphics.pose().popPose();
    }

    private static String fitMoveNameLine(Font font, String line, int width) {
        if (font.width(line) <= width) return line;
        String ellipsis = "…";
        return font.plainSubstrByWidth(line, width - font.width(ellipsis)).stripTrailing() + ellipsis;
    }

    private void moveTooltip(MoveTemplate move, Component state, boolean learned) {
        List<Component> lines = new ArrayList<>();
        lines.add(move.getDisplayName());
        lines.add(label("move_details", move.getElementalType().getDisplayName(),
                move.getPower() > 0 ? Integer.toString((int) move.getPower()) : "–", move.getPp()).withStyle(ChatFormatting.GRAY));
        lines.add(move.getDescription());
        if (learned) lines.add(state);
        if (!learned || mode == Mode.LEVEL_UP) {
            lines.add(Recommendations.source(pokemon, move).copy().withStyle(ChatFormatting.GOLD));
        }
        tooltip(lines);
    }

    private void tooltip(List<Component> components) {
        if (minecraft.screen == null) return;
        int width = Math.max(1, Math.min(170, minecraft.screen.width - 20));
        List<FormattedCharSequence> lines = components.stream()
                .flatMap(line -> minecraft.font.split(line, width).stream()).toList();
        minecraft.screen.setTooltipForNextRenderPass(lines);
    }

    private void drawLine(GuiGraphics graphics, Component text, int x, int y, int width, int color,
                          float maxScale, boolean rightAligned) {
        Font font = minecraft.font;
        int measured = font.width(text);
        float scale = measured == 0 ? maxScale : Math.min(maxScale, (float) width / measured);
        graphics.pose().pushPose();
        graphics.pose().translate(rightAligned ? x + width - measured * scale : x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    private static boolean contains(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static int shade(int color, float amount) {
        return FastColor.ARGB32.lerp(amount, 0xff24252b, color);
    }

    private static MutableComponent label(String suffix, Object... arguments) {
        return Component.translatable("moveset_builder." + suffix, arguments);
    }

    private final class RoleCard {
        private final Role role;
        private final int accent;
        private final PanelButton apply;
        private List<MoveTemplate> moves = List.of();
        private List<Change> changes = List.of();
        private int y;

        private RoleCard(Role role) {
            this.role = role;
            accent = switch (role) {
                case ATTACK -> 0xffdf926f;
                case DEFENSE -> 0xff7fafe6;
                case SUPPORT -> 0xffc09bde;
                case CAPTURE -> 0xff78cabb;
            };
            apply = new PanelButton(getX() + 8, 0, CARD_WIDTH - 8, 12, label("apply"), accent, button -> {
                if (canApply() && !changes.isEmpty()) {
                    ClientPlayNetworking.send(new MovesetBuilder.Apply(pokemon.getUuid(), role, mode));
                }
            }) {
                @Override
                protected MutableComponent createNarrationMessage() {
                    return Component.translatable(role.key()).append(" · ").append(getMessage());
                }
            };
            controls.add(apply);
        }
    }

    private class PanelButton extends Button {
        private final int accent;
        private boolean selected;

        private PanelButton(int x, int y, int width, int height, Component text, int accent, OnPress onPress) {
            super(x, y, width, height, text, onPress, DEFAULT_NARRATION);
            this.accent = accent;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            renderFace(graphics, isHoveredOrFocused());
        }

        private void renderFace(GuiGraphics graphics, boolean highlighted) {
            int x = getX();
            int y = getY();
            graphics.fill(x, y, x + width, y + height, selected || highlighted ? accent : shade(accent, 0.34f));
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1,
                    shade(accent, selected ? 0.29f : active && highlighted ? 0.39f : 0.10f));
            int color = active ? selected ? READY : TEXT : FADED;
            Component text = getMessage();
            int textWidth = Math.min(width - 6, Math.round(minecraft.font.width(text) * 0.88f));
            drawLine(graphics, text, x + (width - textWidth) / 2, y + (height - 8) / 2,
                    textWidth, color, 0.88f, false);
        }
    }
}
