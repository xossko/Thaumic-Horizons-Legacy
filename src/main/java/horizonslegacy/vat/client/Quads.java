package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.model.data.ModelData;

/** Drawing a baked model's quads, by the model's name. */
final class Quads {
    private static final int VERTEX = 8;

    private Quads() {
    }

    private static void each(ResourceLocation model, Consumer<BakedQuad> each) {
        BakedModel baked = Minecraft.getInstance().getModelManager().getModel(model);
        RandomSource random = RandomSource.create(42);
        for (Direction side : Direction.values()) {
            baked.getQuads(null, side, random, ModelData.EMPTY, null).forEach(each);
        }
        baked.getQuads(null, null, random, ModelData.EMPTY, null).forEach(each);
    }

    /** As a solid thing, into a buffer for entities. */
    static void solid(ResourceLocation model, PoseStack pose, VertexConsumer to, int light) {
        each(model, quad -> to.putBulkData(pose.last(), quad, 1f, 1f, 1f, light, OverlayTexture.NO_OVERLAY));
    }

    /** As a light or a glass, into a buffer of position, colour, texture and light: only the quads that look to the sides asked for. */
    static void clear(ResourceLocation model, PoseStack pose, VertexConsumer to, float red, float green, float blue, float alpha, int light, Predicate<Direction> sides) {
        each(model, quad -> {
            int[] data = quad.getVertices();
            int length = data.length / 4;
            if (length < VERTEX || !sides.test(quad.getDirection())) {
                return;
            }
            for (int i = 0; i < 4; i++) {
                int at = i * length;
                to.vertex(pose.last().pose(), Float.intBitsToFloat(data[at]), Float.intBitsToFloat(data[at + 1]), Float.intBitsToFloat(data[at + 2]))
                        .color(red, green, blue, alpha).uv(Float.intBitsToFloat(data[at + 4]), Float.intBitsToFloat(data[at + 5])).uv2(light).endVertex();
            }
        });
    }
}
