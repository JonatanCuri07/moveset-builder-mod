package dev.movesetbuilder.client.mixin;

import com.cobblemon.mod.common.client.gui.summary.Summary;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(Screen.class)
abstract class ScreenTooltipMixin {
    @WrapOperation(method = "renderWithTooltip", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphics;renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;II)V"))
    private void movesetBuilder$raiseSummaryTooltip(GuiGraphics graphics, Font font,
                                                   List<FormattedCharSequence> lines, ClientTooltipPositioner positioner,
                                                   int mouseX, int mouseY, Operation<Void> renderTooltip) {
        if (!((Object) this instanceof Summary)) {
            renderTooltip.call(graphics, font, lines, positioner, mouseX, mouseY);
            return;
        }

        // Cobblemon draws its summary widgets on a pose translated to Z=1000.
        // Start on the same layer so Minecraft's tooltip depth offset draws above them.
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0, 0, 1000);
            renderTooltip.call(graphics, font, lines, positioner, mouseX, mouseY);
        } finally {
            graphics.pose().popPose();
        }
    }
}
