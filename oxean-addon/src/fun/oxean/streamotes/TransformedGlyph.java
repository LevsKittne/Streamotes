package fun.oxean.streamotes;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Style;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import xeed.mc.streamotes.EmoticonGlyph;
import xeed.mc.streamotes.emoticon.Emoticon;

public final class TransformedGlyph extends EmoticonGlyph {
    private final Emoticon icon;
    private final int flags;
    private final int tint;

    public TransformedGlyph(Emoticon icon, float x, float y, float width, float height, int tint, int flags) {
        super(icon, x, y, width, height, tint);
        this.icon = icon;
        this.flags = flags;
        this.tint = tint;
    }

    @Override
    public TextRenderable.Styled createGlyph(float x, float y, int color, int shadow, Style style, float bold, float offset) {
        var original = super.createGlyph(x, y, color, shadow, style, bold, offset);
        var hoverStyle = style.withInsertion(null);
        return new TextRenderable.Styled() {
            @Override
            public void render(Matrix4fc transform, VertexConsumer vertices, int light, boolean seeThrough) {
                if ((flags & (ChatLayers.FLIP_X | ChatLayers.FLIP_Y | ChatLayers.ROTATED)) == 0) {
                    original.render(transform, vertices, light, seeThrough);
                    return;
                }
                if (icon.isAnimated()) {
                    icon.updateAnimation();
                }
                Matrix4f matrix = new Matrix4f(transform);
                corner(matrix, vertices, light, original.left(), original.bottom(), 0, 1);
                corner(matrix, vertices, light, original.right(), original.bottom(), 1, 1);
                corner(matrix, vertices, light, original.right(), original.top(), 1, 0);
                corner(matrix, vertices, light, original.left(), original.top(), 0, 0);
            }

            @Override
            public RenderType renderType(Font.DisplayMode mode) {
                return original.renderType(mode);
            }

            @Override
            public GpuTextureView textureView() {
                return original.textureView();
            }

            @Override
            public RenderPipeline guiPipeline() {
                return original.guiPipeline();
            }

            @Override
            public float left() {
                return original.left();
            }

            @Override
            public float top() {
                return original.top();
            }

            @Override
            public float right() {
                return original.right();
            }

            @Override
            public float bottom() {
                return original.bottom();
            }

            @Override
            public Style style() {
                return hoverStyle;
            }
        };
    }

    private void corner(Matrix4f matrix, VertexConsumer vertices, int light, float x, float y, int dx, int dy) {
        int u = dx;
        int v = dy;
        if ((flags & ChatLayers.RIGHT) != 0) {
            u = dy;
            v = 1 - dx;
        } else if ((flags & ChatLayers.LEFT) != 0) {
            u = 1 - dy;
            v = dx;
        }
        if ((flags & ChatLayers.FLIP_X) != 0) {
            u = 1 - u;
        }
        if ((flags & ChatLayers.FLIP_Y) != 0) {
            v = 1 - v;
        }
        float texX = (icon.getCurrentFrameTexCoordX() + u * icon.getWidth()) / (float) icon.getSheetWidth();
        float texY = (icon.getCurrentFrameTexCoordY() + v * icon.getHeight()) / (float) icon.getSheetHeight();
        vertices.addVertex(matrix, x, y, 0).setColor(tint).setUv(texX, texY).setLight(light);
    }
}
