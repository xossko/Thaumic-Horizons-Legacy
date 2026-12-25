package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import horizonslegacy.planar.FiniteLightningBolt;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.fx.ClientLook;

/** Lightning that begins at its cloud and not in the sky (Thaumic Horizons' RenderLightningBoltFinite). */
final class FiniteBoltRenderer extends EntityRenderer<FiniteLightningBolt> {
    private static final ResourceLocation WHITE = new ResourceLocation("textures/misc/white.png");
    private static final int SHELLS = 4;
    private static final int PIECES = 8;

    FiniteBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FiniteLightningBolt bolt, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        // a shader pack lights up the game's own lightning by its name and would leave this one dull
        ClientLook look = ThaumicLegacyApi.clientLook();
        VertexConsumer to = buffers.getBuffer(look.shaderPackInUse() ? look.effectType(WHITE, true) : RenderType.lightning());
        Matrix4f matrix = pose.last().pose();
        float height = Math.max(1, bolt.length() - 0.7f);
        float step = height / PIECES;
        float swing = Math.min(0.6f, step * 0.55f);
        for (int shell = 0; shell < SHELLS; shell++) {
            RandomSource random = RandomSource.create(bolt.seed);
            float half = 0.02f + 0.045f * shell;
            float x = 0;
            float z = 0;
            for (int piece = 0; piece < PIECES; piece++) {
                float nextX = (random.nextFloat() * 2 - 1) * swing;
                float nextZ = (random.nextFloat() * 2 - 1) * swing;
                float low = half * (1 + piece * 0.12f);
                float high = half * (1 + (piece + 1) * 0.12f);
                piece(matrix, to, x, piece * step, z, low, nextX, (piece + 1) * step, nextZ, high);
                if (piece > 1 && random.nextInt(3) == 0) { // a branch, down and away
                    float awayX = nextX + (random.nextFloat() * 2 - 1) * swing * 3;
                    float awayZ = nextZ + (random.nextFloat() * 2 - 1) * swing * 3;
                    piece(matrix, to, awayX, (piece - 0.6f) * step, awayZ, half * 0.3f, nextX, (piece + 1) * step, nextZ, half * 0.8f);
                }
                x = nextX;
                z = nextZ;
            }
        }
    }

    /** The four sides of a straight piece, from a low place up to a high one. */
    private static void piece(Matrix4f matrix, VertexConsumer to, float x, float y, float z, float half, float topX, float topY, float topZ, float topHalf) {
        for (int side = 0; side < 4; side++) {
            float a = side == 1 || side == 2 ? 1 : -1;
            float b = side >= 2 ? 1 : -1;
            float c = side == 0 || side == 1 ? 1 : -1;
            float d = side == 1 || side == 2 ? 1 : -1;
            corner(matrix, to, x + a * half, y, z + b * half);
            corner(matrix, to, topX + a * topHalf, topY, topZ + b * topHalf);
            corner(matrix, to, topX + c * topHalf, topY, topZ + d * topHalf);
            corner(matrix, to, x + c * half, y, z + d * half);
        }
    }

    private static void corner(Matrix4f matrix, VertexConsumer to, float x, float y, float z) {
        // plain lightning takes no picture and no light, and passes over them
        to.vertex(matrix, x, y, z).color(0.45f, 0.45f, 0.5f, 0.3f).uv(0.5f, 0.5f).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(FiniteLightningBolt bolt) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
