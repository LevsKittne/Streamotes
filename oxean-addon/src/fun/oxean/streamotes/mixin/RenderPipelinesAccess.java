package fun.oxean.streamotes.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderPipelines.class)
public interface RenderPipelinesAccess {
    @Accessor("GUI_TEXTURED_SNIPPET")
    static RenderPipeline.Snippet oxean$guiTextured() {
        throw new AssertionError();
    }

    @Invoker("register")
    static RenderPipeline oxean$register(RenderPipeline pipeline) {
        throw new AssertionError();
    }
}
