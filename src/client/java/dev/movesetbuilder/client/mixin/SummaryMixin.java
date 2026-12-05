package dev.movesetbuilder.client.mixin;

import com.cobblemon.mod.common.client.gui.summary.Summary;
import com.cobblemon.mod.common.client.gui.summary.widgets.screens.SummaryTab;
import com.cobblemon.mod.common.pokemon.Pokemon;
import dev.movesetbuilder.MovesetBuilder;
import dev.movesetbuilder.Recommendations.Mode;
import dev.movesetbuilder.Recommendations.Role;
import dev.movesetbuilder.client.MovesetWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(Summary.class)
abstract class SummaryMixin extends Screen {
    @Unique private static final int MOVESET_BUILDER_TAB = 4;
    @Shadow(remap = false) @Final private List<SummaryTab> summaryTabs;
    @Shadow(remap = false) @Final private boolean editable;
    @Shadow(remap = false) private Pokemon selectedPokemon;
    @Shadow(remap = false) private AbstractWidget mainScreen;
    @Unique private Role movesetBuilder$role;
    @Unique private Mode movesetBuilder$mode = Mode.RECOMMENDED;

    protected SummaryMixin(Component title) {
        super(title);
    }

    @Invoker(value = "displayMainScreen", remap = false)
    abstract void movesetBuilder$openPage(int index);

    // Add the tab before Summary selects and registers its tabs, including after a resize.
    @Inject(method = "init", at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;", remap = false))
    private void movesetBuilder$addTab(CallbackInfo ci) {
        int x = (width - Summary.BASE_WIDTH) / 2 + 78;
        int y = (height - Summary.BASE_HEIGHT) / 2 - 1;
        for (int index = 0; index < summaryTabs.size(); index++) {
            summaryTabs.get(index).setX(x + 24 * index);
        }
        Component title = Component.translatable("moveset_builder.title");
        SummaryTab tab = new SummaryTab(x + 24 * MOVESET_BUILDER_TAB, y, null,
                MovesetBuilder.id("textures/gui/summary_tab_icon_moveset.png"),
                button -> movesetBuilder$openPage(MOVESET_BUILDER_TAB));
        tab.setMessage(title);
        tab.setTooltip(Tooltip.create(title));
        summaryTabs.add(tab);
    }

    // The native switch handles cleanup, the active tab and the side panel before mounting this widget.
    @Inject(method = "displayMainScreen", remap = false, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "mainScreen", ordinal = 4))
    private void movesetBuilder$createPage(int index, CallbackInfo ci) {
        if (index != MOVESET_BUILDER_TAB) return;
        int x = (width - Summary.BASE_WIDTH) / 2 + 77;
        int y = (height - Summary.BASE_HEIGHT) / 2 + 12;
        mainScreen = new MovesetWidget(x, y, selectedPokemon, editable, movesetBuilder$role,
                role -> movesetBuilder$role = role, movesetBuilder$mode, mode -> movesetBuilder$mode = mode);
    }
}
