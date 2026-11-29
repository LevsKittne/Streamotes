package fun.oxean.streamotes;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import fun.oxean.streamotes.mixin.RenderPipelinesAccess;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

final class EmoteShaders {
    private static final RenderPipeline PARTY = pipeline("party", true, false);
    private static final RenderPipeline CURSED = pipeline("cursed", false, true);
    private static final RenderPipeline PARTY_CURSED = pipeline("party_cursed", true, true);

    private EmoteShaders() {
    }

    static void register() {
        RenderPipelinesAccess.oxean$register(PARTY);
        RenderPipelinesAccess.oxean$register(CURSED);
        RenderPipelinesAccess.oxean$register(PARTY_CURSED);
    }

    private static RenderPipeline pipeline(String name, boolean party, boolean cursed) {
        var builder = RenderPipeline.builder(RenderPipelinesAccess.oxean$guiTextured())
            .withLocation(id("pipeline/emote_" + name))
            .withFragmentShader(id("core/emote_filter"));
        if (party) {
            builder.withShaderDefine("OXEAN_PARTY");
        }
        if (cursed) {
            builder.withShaderDefine("OXEAN_CURSED");
        }
        return builder.build();
    }

    static RenderPipeline forFlags(int flags) {
        return switch (flags & (ChatLayers.PARTY | ChatLayers.CURSED)) {
            case ChatLayers.PARTY -> PARTY;
            case ChatLayers.CURSED -> CURSED;
            case ChatLayers.PARTY | ChatLayers.CURSED -> PARTY_CURSED;
            default -> RenderPipelines.GUI_TEXTURED;
        };
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("oxean_streamotes", path);
    }
}
