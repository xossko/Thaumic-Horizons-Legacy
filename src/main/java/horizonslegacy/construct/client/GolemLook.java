package horizonslegacy.construct.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import horizonslegacy.construct.AnimatedGolem;
import horizonslegacy.construct.GolemBodies;
import horizonslegacy.construct.GolemKind;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import thaumiclegacy.api.ThaumicLegacyApi;

/** Animated golems look like Thaumic Legacy's, in the skin of their block; a coreless one glows green when its health comes back. */
final class GolemLook extends EntityRenderer<AnimatedGolem> {
    private static final int MOST = 1024;
    /** The blocks of the working golems in sight, by their data: it is asked for several times a frame. */
    private static final Map<CompoundTag, BlockState> BODIES = new HashMap<>();

    private final EntityRenderer<AnimatedGolem> golem;

    private GolemLook(EntityRendererProvider.Context context, EntityRenderer<AnimatedGolem> golem) {
        super(context);
        this.golem = golem;
        this.shadowRadius = 0.25f;
    }

    static EntityRendererProvider<AnimatedGolem> coreless() {
        EntityRendererProvider<AnimatedGolem> look = ThaumicLegacyApi.clientRenderers().golem(golem -> GolemSkins.of(golem.body()));
        return context -> new GolemLook(context, look.create(context));
    }

    /** The skins of the working ones. */
    static void working() {
        for (GolemKind kind : GolemKind.values()) {
            ThaumicLegacyApi.clientRenderers().golemTexture(GolemBodies.id(kind), GolemLook::skin);
        }
    }

    private static ResourceLocation skin(CompoundTag data) {
        BlockState body = BODIES.get(data);
        if (body == null) {
            if (BODIES.size() >= MOST) {
                BODIES.clear();
            }
            body = GolemBodies.body(data);
            BODIES.put(data.copy(), body);
        }
        return GolemSkins.of(body);
    }

    @Override
    public void render(AnimatedGolem entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float glow = entity.glow();
        golem.render(entity, yaw, partial, pose, glow > 0f ? type -> new Tinted(buffers.getBuffer(type), glow) : buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(AnimatedGolem entity) {
        return golem.getTextureLocation(entity);
    }

    /** Draws greener: half of the red and the blue goes as the glow fades, then all is back. */
    private record Tinted(VertexConsumer out, float glow) implements VertexConsumer {
        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            out.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            float rest = Mth.clamp(0.5f + glow / 2, 0f, 1f);
            out.color((int) (red * rest), (int) (green * Math.min(1f, 0.9f + glow)), (int) (blue * rest), alpha);
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            out.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            out.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            out.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            out.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            out.endVertex();
        }

        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
            out.defaultColor(red, green, blue, alpha);
        }

        @Override
        public void unsetDefaultColor() {
            out.unsetDefaultColor();
        }
    }
}
