package horizonslegacy.soul.client;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import horizonslegacy.soul.SoulJarBlockEntity;
import horizonslegacy.vat.CreatureData;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** What is seen through a soul jar's glass: a small creature, or the light of a soul (Thaumic Horizons' TileJarTHRenderer). */
class SoulJarRenderer implements BlockEntityRenderer<SoulJarBlockEntity> {
    private static final float SCALE = 0.25f;
    /** The room inside the glass, for a creature turned any way. */
    private static final float WIDE = 0.42f;
    private static final float TALL = 0.6f;
    /** Creatures made of jars' data to be drawn, by the data itself; nothing for data no creature can be made of. */
    private static final Cache<CompoundTag, Optional<LivingEntity>> SHOWN = CacheBuilder.newBuilder().weakKeys().expireAfterAccess(1, TimeUnit.MINUTES).build();

    SoulJarRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SoulJarBlockEntity jar, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (jar.holdsCreature()) {
            creature(jar.creature(), jar.getBlockPos().hashCode() * 45, partialTick, pose, buffers, light);
        } else if (jar.holdsSoul()) {
            soul(pose, buffers);
        }
    }

    static void soul(PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(0.5, 0.4, 0.5);
        SoulLight.small(pose, buffers);
        pose.popPose();
    }

    static void creature(CompoundTag data, float turn, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        LivingEntity creature = shown(data);
        if (creature == null) {
            return;
        }
        float scale = Math.min(SCALE, Math.min(WIDE / Math.max(creature.getBbWidth(), 0.1f), TALL / Math.max(creature.getBbHeight(), 0.1f)));
        pose.pushPose();
        pose.translate(0.5, 0.07, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.scale(scale, scale, scale);
        EntityRenderDispatcher renderers = Minecraft.getInstance().getEntityRenderDispatcher();
        renderers.setRenderShadow(false);
        renderers.render(creature, 0, 0, 0, 0, partialTick, pose, buffers, light);
        renderers.setRenderShadow(true);
        pose.popPose();
    }

    /** The creatures belong to the world they were made for. */
    static void forget() {
        SHOWN.invalidateAll();
    }

    @Nullable
    private static LivingEntity shown(CompoundTag data) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        Optional<LivingEntity> known = SHOWN.getIfPresent(data);
        if (known == null) {
            known = Optional.ofNullable(still(CreatureData.create(data, level)));
            SHOWN.put(data, known);
        }
        LivingEntity creature = known.orElse(null);
        if (creature != null) {
            creature.tickCount = (int) (level.getGameTime() % Integer.MAX_VALUE);
        }
        return creature;
    }

    @Nullable
    private static LivingEntity still(@Nullable LivingEntity creature) {
        if (creature != null) {
            creature.setCustomNameVisible(false);
            creature.setYRot(0);
            creature.yBodyRot = creature.yBodyRotO = creature.yHeadRot = creature.yHeadRotO = creature.yRotO = 0;
            creature.setXRot(0);
            creature.xRotO = 0;
        }
        return creature;
    }
}
