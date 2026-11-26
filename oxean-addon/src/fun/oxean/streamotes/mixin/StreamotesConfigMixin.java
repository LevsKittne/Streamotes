package fun.oxean.streamotes.mixin;

import fun.oxean.streamotes.StreamotesPack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "xeed.mc.streamotes.Streamotes", remap = false)
abstract class StreamotesConfigMixin {
    @Shadow
    private void reloadEmoticons() {
        throw new AssertionError();
    }

    @Inject(method = "onReceiveJsonPacket", at = @At("TAIL"))
    private void oxean$configured(String json, CallbackInfo callback) {
        StreamotesPack.configured(this::reloadEmoticons);
    }
}
