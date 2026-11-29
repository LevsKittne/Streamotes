package fun.oxean.streamotes.mixin;

import fun.oxean.streamotes.ChatLayers;
import fun.oxean.streamotes.TransformedGlyph;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xeed.mc.streamotes.Compat;
import xeed.mc.streamotes.DrawerCommons;
import xeed.mc.streamotes.EmoticonGlyph;
import xeed.mc.streamotes.GlyphCommons;

@Mixin(value = GlyphCommons.class, remap = false)
abstract class ChatGlyphMixin {
    @Unique
    private static final BakedGlyph oxean$empty = new EmptyGlyph(0f).bake(null);
    @Unique
    private static final Map<DrawerCommons.State, float[]> oxean$anchors = new WeakHashMap<>();

    @Inject(method = "atDrawGlyph", at = @At("HEAD"), cancellable = true)
    private static void oxean$positionLayer(DrawerCommons.State state, boolean shadow, float x, float y,
                                          BakedGlyph original, CallbackInfoReturnable<BakedGlyph> result) {
        if (state.length == 0) {
            oxean$anchors.remove(state);
            return;
        }
        var icon = Compat.getEmote(state.style);
        int flags = ChatLayers.flags(state.style);
        if (shadow || icon == null || flags < 0) {
            oxean$anchors.remove(state);
            return;
        }

        boolean overlay = ChatLayers.isOverlay(flags);
        if (!icon.getTexture().isLoaded()) {
            if (!overlay) oxean$anchors.remove(state);
            icon.requestTexture();
            result.setReturnValue(oxean$empty);
            return;
        }

        Minecraft client = Minecraft.getInstance();
        float height = ChatLayers.lineHeight(client);
        float spacing = (height - client.font.lineHeight) * .5f;
        var size = ChatLayers.size(icon, flags, height);
        float width = size.width();
        if (!overlay) {
            oxean$anchors.put(state, new float[] {x, y, width});
        } else {
            float[] anchor = oxean$anchors.get(state);
            if (anchor == null || y != anchor[1] || Math.abs(x - anchor[0] - anchor[2]) >= .25f) {
                result.setReturnValue(oxean$empty);
                return;
            }
            width = Math.min(width, anchor[2]);
            x = anchor[0] + (anchor[2] - width) * .5f;
        }
        y += (height - size.height()) * .5f - spacing - 1f;
        if ((flags & (ChatLayers.FLIP_X | ChatLayers.FLIP_Y | ChatLayers.ROTATED)) != 0) {
            result.setReturnValue(new TransformedGlyph(icon, x, y, width, size.height(), state.color, flags));
        } else {
            result.setReturnValue(new EmoticonGlyph(icon, x, y, width, size.height(), state.color));
        }
    }
}
