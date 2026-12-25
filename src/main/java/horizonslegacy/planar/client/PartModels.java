package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import horizonslegacy.HorizonsLegacy;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;

/** The parts of the area's machines that move or shine, baked as models of their own. */
final class PartModels {
    static final ResourceLocation SHARD = HorizonsLegacy.id("block/ethereal_shard");
    static final ResourceLocation PEARL = part("recombinator_pearl");
    static final ResourceLocation KEYSTONE = part("receptacle_keystone");
    static final ResourceLocation MONITOR_FRAME = part("node_monitor_frame");
    static final ResourceLocation MONITOR_SCREEN = part("node_monitor_screen");
    static final ResourceLocation MONITOR_SCREEN_ACTIVE = part("node_monitor_screen_active");
    static final ResourceLocation AMPLIFIER_LOCK = part("transduction_amplifier_lock");
    static final ResourceLocation AMPLIFIER_LOCK_GLOW = part("transduction_amplifier_lock_glow");
    static final ResourceLocation AMPLIFIER_PISTON = part("transduction_amplifier_piston");
    static final ResourceLocation AMPLIFIER_PISTON_GLOW = part("transduction_amplifier_piston_glow");
    private static final List<ResourceLocation> ALL = List.of(SHARD, PEARL, KEYSTONE, MONITOR_FRAME, MONITOR_SCREEN, MONITOR_SCREEN_ACTIVE, AMPLIFIER_LOCK,
            AMPLIFIER_LOCK_GLOW, AMPLIFIER_PISTON, AMPLIFIER_PISTON_GLOW);
    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
    private static final RandomSource RANDOM = RandomSource.create(0);

    private PartModels() {
    }

    private static ResourceLocation part(String name) {
        return HorizonsLegacy.id("block/part/" + name);
    }

    static void register(ModelEvent.RegisterAdditional event) {
        ALL.forEach(event::register);
    }

    static void solid(PoseStack pose, MultiBufferSource buffers, ResourceLocation part, int colour, int light, int overlay) {
        draw(pose, buffers, Sheets.cutoutBlockSheet(), part, colour, light, overlay);
    }

    static void clear(PoseStack pose, MultiBufferSource buffers, ResourceLocation part, int colour, int light, int overlay) {
        draw(pose, buffers, Sheets.translucentCullBlockSheet(), part, colour, light, overlay);
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, RenderType type, ResourceLocation part, int colour, int light, int overlay) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(part);
        VertexConsumer to = buffers.getBuffer(type);
        float red = (colour >> 16 & 255) / 255f;
        float green = (colour >> 8 & 255) / 255f;
        float blue = (colour & 255) / 255f;
        for (Direction side : SIDES) {
            for (BakedQuad quad : model.getQuads(null, side, RANDOM, ModelData.EMPTY, null)) {
                to.putBulkData(pose.last(), quad, red, green, blue, light, overlay);
            }
        }
    }
}
