package fun.oxean.streamotes.mixin;

import fun.oxean.streamotes.EmoteTooltip;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
abstract class EmoteTooltipMixin {
    @Invoker("setTooltipForNextFrameInternal")
    protected abstract void oxean$queueTooltip(Font font, List<ClientTooltipComponent> parts, int x, int y,
        ClientTooltipPositioner positioner, Identifier background, boolean replace);

    @Inject(method = "componentHoverEffect", at = @At("HEAD"), cancellable = true)
    private void oxean$showEmoteTooltip(Font font, Style style, int x, int y, CallbackInfo result) {
        if (!(style.getHoverEvent() instanceof HoverEvent.ShowText hover)) {
            return;
        }
        var graphics = (GuiGraphicsExtractor) (Object) this;
        int maxWidth = Math.clamp(graphics.guiWidth() - 24, 1, 180);
        var parts = EmoteTooltip.layout(hover.value(), font, maxWidth);
        if (!parts.isEmpty()) {
            oxean$queueTooltip(font, parts, x, y, DefaultTooltipPositioner.INSTANCE, null, false);
            result.cancel();
        }
    }
}
