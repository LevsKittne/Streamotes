package fun.oxean.streamotes.mixin;

import fun.oxean.streamotes.ChatLayers;
import net.minecraft.client.StringSplitter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import xeed.mc.streamotes.Compat;

@Mixin(StringSplitter.class)
abstract class ChatWidthMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static StringSplitter.WidthProvider oxean$measureEmotes(StringSplitter.WidthProvider original) {
        return (codePoint, style) -> {
            if (codePoint == ChatLayers.PLACEHOLDER) {
                int flags = ChatLayers.flags(style);
                if (flags >= 0) {
                    var icon = Compat.getEmote(style);
                    if (icon != null) {
                        return ChatLayers.advance(icon, flags);
                    }
                }
            }
            return original.getWidth(codePoint, style);
        };
    }
}
