package fun.oxean.streamotes.mixin;

import fun.oxean.streamotes.StreamotesPack;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "xeed.mc.streamotes.addon.TwitchEmotesAPI", remap = false)
abstract class EmoteHttpMixin {
    @Inject(method = "openStream", at = @At("HEAD"), cancellable = true)
    private static void oxean$openPackResource(URI uri, CallbackInfoReturnable<InputStream> result) {
        InputStream source = StreamotesPack.open(uri);
        if (source != null) {
            result.setReturnValue(source);
        }
    }

    @Inject(method = "getChannelId", at = @At("HEAD"), cancellable = true)
    private static void oxean$packedChannel(String name, CallbackInfoReturnable<String> result) {
        if (StreamotesPack.hasPack() && name.equalsIgnoreCase("bratishkinoff")) {
            result.setReturnValue(StreamotesPack.CHANNEL_ID);
        }
    }

    @Redirect(method = {"openStream", "makeGQL"}, at = @At(value = "INVOKE",
        target = "Ljava/net/http/HttpClient;send(Ljava/net/http/HttpRequest;Ljava/net/http/HttpResponse$BodyHandler;)Ljava/net/http/HttpResponse;"), require = 2)
    private static <T> HttpResponse<T> oxean$trackTimeout(HttpClient client, HttpRequest request,
            HttpResponse.BodyHandler<T> handler) throws IOException, InterruptedException {
        try {
            HttpResponse<T> response = client.send(request, handler);
            if (response.statusCode() == 403 || response.statusCode() == 451) {
                StreamotesPack.failed(request.uri(), null);
            }
            return response;
        } catch (IOException e) {
            StreamotesPack.failed(request.uri(), e);
            throw e;
        }
    }
}
