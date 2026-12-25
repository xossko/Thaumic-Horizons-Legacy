package horizonslegacy.vat.client;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** Buffers through which everything is drawn half there, whatever its own render type: for a creature that is still growing. */
record FadingBuffers(MultiBufferSource buffers, float strength) implements MultiBufferSource {
    /** The types of textures are made once each; some others are made anew each frame, as that of a charged creeper's glow, and must not pile up. */
    private static final LoadingCache<RenderType, RenderType> BLENDED = CacheBuilder.newBuilder().maximumSize(64).build(CacheLoader.from(Blended::new));

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return new Faded(buffers.getBuffer(BLENDED.getUnchecked(type)), strength);
    }

    /** A type drawn as it is, but blended by its alpha. */
    private static final class Blended extends RenderType {
        private Blended(RenderType type) {
            super("horizonslegacy_fading_" + type, type.format(), type.mode(), type.bufferSize(), false, true, () -> {
                type.setupRenderState();
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                        GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            }, () -> {
                RenderSystem.disableBlend();
                RenderSystem.defaultBlendFunc();
                type.clearRenderState();
            });
        }
    }

    private record Faded(VertexConsumer to, float strength) implements VertexConsumer {
        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            to.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            to.color(red, green, blue, (int) (alpha * strength));
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            to.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            to.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            to.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            to.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            to.endVertex();
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            to.defaultColor(red, green, blue, (int) (alpha * strength));
        }

        @Override
        public void unsetDefaultColor() {
            to.unsetDefaultColor();
        }
    }
}
