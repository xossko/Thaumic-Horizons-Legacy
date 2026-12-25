package horizonslegacy.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.HorizonsLegacy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;

/** A part of a machine's model that its renderer moves: models/block/part/&lt;name&gt;.json, lit and shaded as the block itself is. */
public record PartModel(ResourceLocation id) {
    private static final long SEED = 42;

    public static PartModel of(String name) {
        return new PartModel(HorizonsLegacy.id("block/part/" + name));
    }

    /** Has the part loaded with the blocks' models. */
    public void register(ModelEvent.RegisterAdditional event) {
        event.register(id);
    }

    /** Draws the part where the pose says, with the light of the machine's place. */
    public void draw(BlockEntity machine, PoseStack pose, MultiBufferSource buffers, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = machine.getLevel();
        if (level == null) {
            return;
        }
        BlockPos pos = machine.getBlockPos();
        BlockState state = machine.getBlockState();
        BakedModel model = minecraft.getModelManager().getModel(id);
        RandomSource random = RandomSource.create(SEED);
        for (RenderType type : model.getRenderTypes(state, random, ModelData.EMPTY)) {
            minecraft.getBlockRenderer().getModelRenderer().tesselateWithoutAO(level, model, state, pos, pose, buffers.getBuffer(RenderTypeHelper.getMovingBlockRenderType(type)),
                    false, random, SEED, overlay, ModelData.EMPTY, type);
        }
    }

    /** Draws the part of a machine that is an item. */
    public void drawItem(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getModelManager().getModel(id);
        BlockState none = Blocks.AIR.defaultBlockState();
        for (RenderType type : model.getRenderTypes(none, RandomSource.create(SEED), ModelData.EMPTY)) {
            minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderTypeHelper.getEntityRenderType(type, false)), none, model,
                    1, 1, 1, light, overlay, ModelData.EMPTY, type);
        }
    }
}
