package horizonslegacy.soul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.soul.SoulContent;
import horizonslegacy.vat.CreatureJar;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.client.model.data.ModelData;

/** How the area's items are drawn where a model alone does not do. */
public final class SoulItemLooks {
    private SoulItemLooks() {
    }

    /** A jar shows what is in it. */
    public static void soulJar(Consumer<IClientItemExtensions> consumer) {
        drawnBy(consumer, Jar::new);
    }

    /** The brain floats in the inspiratron on the item too. */
    public static void inspiratron(Consumer<IClientItemExtensions> consumer) {
        drawnBy(consumer, Inspiratron::new);
    }

    /** The brains and their brine are in the soulforge on the item too. */
    public static void soulforge(Consumer<IClientItemExtensions> consumer) {
        drawnBy(consumer, Soulforge::new);
    }

    private static void drawnBy(Consumer<IClientItemExtensions> consumer, Supplier<BlockEntityWithoutLevelRenderer> maker) {
        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = maker.get();
                }
                return renderer;
            }
        });
    }

    private static void block(Block block, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffers, light, overlay, ModelData.EMPTY, null);
    }

    private static final class Jar extends BlockEntityWithoutLevelRenderer {
        private Jar() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack jar, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            CompoundTag data = BlockItem.getBlockEntityData(jar);
            if (CreatureJar.holdsCreature(jar)) {
                SoulJarRenderer.creature(data.getCompound(CreatureJar.CREATURE), 0, 0, pose, buffers, light);
            } else if (CreatureJar.holdsSoul(jar)) {
                SoulJarRenderer.soul(pose, buffers);
            }
            block(SoulContent.SOUL_JAR.get(), pose, buffers, light, overlay);
        }
    }

    private static final class Inspiratron extends BlockEntityWithoutLevelRenderer {
        private final InspiratronRenderer inside = new InspiratronRenderer(Minecraft.getInstance().getEntityModels());

        private Inspiratron() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            inside.brain(0, 0, pose, buffers, light);
            block(SoulContent.INSPIRATRON.get(), pose, buffers, light, overlay);
        }
    }

    private static final class Soulforge extends BlockEntityWithoutLevelRenderer {
        private final SoulforgeRenderer inside = new SoulforgeRenderer(Minecraft.getInstance().getEntityModels());

        private Soulforge() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            inside.brains(0, pose, buffers, light);
            SoulforgeRenderer.BRINE.drawItem(pose, buffers, light, overlay);
            block(SoulContent.SOULFORGE.get(), pose, buffers, light, overlay);
        }
    }
}
