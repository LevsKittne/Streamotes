package fun.oxean.streamotes.mixin;

import fun.oxean.streamotes.ChatLayers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xeed.mc.streamotes.Compat;
import xeed.mc.streamotes.DrawerCommons;

@Mixin(value = DrawerCommons.class, remap = false)
abstract class ChatAdvanceMixin {
    @Inject(method = "beforeAccept", at = @At("HEAD"), cancellable = true)
    private static void oxean$singleGlyph(DrawerCommons.State state, int codePoint, CallbackInfo result) {
        if (codePoint == ChatLayers.PLACEHOLDER && ChatLayers.flags(state.style) >= 0) {
            var icon = Compat.getEmote(state.style);
            if (icon != null) {
                state.length = icon.getName().length();
                result.cancel();
            }
        }
    }

    @Inject(method = "atGetAdvance", at = @At("HEAD"), cancellable = true)
    private static void oxean$chatAdvance(DrawerCommons.State state, CallbackInfoReturnable<Float> result) {
        if (state.length == 0) {
            return;
        }
        int flags = ChatLayers.flags(state.style);
        if (flags >= 0) {
            var icon = Compat.getEmote(state.style);
            if (icon != null) {
                result.setReturnValue(ChatLayers.advance(icon, flags));
            }
        }
    }
}
