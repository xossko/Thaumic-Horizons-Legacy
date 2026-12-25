package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.vat.InjectorItem;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** The injector: its bow bends as it is drawn, and its drum turns to the next chamber after a shot (Thaumic Horizons' ItemInjectorRender). */
final class InjectorItemRenderer extends BlockEntityWithoutLevelRenderer {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(HorizonsLegacy.id("injector"), "main");
    private static final ResourceLocation TEXTURE = HorizonsLegacy.id("textures/models/injector.png");
    private static final float BEND = (float) Math.PI / 16;
    private static final float TIP_BEND = (float) Math.PI / 4;
    private static final float TIP_REST = 0.349f;
    /** Half a turn of the drum for each shot, in so many milliseconds. */
    private static final float HALF_TURN = 1500;
    private static final int STRING = 0x000000;
    private final Map<Player, Drum> drums = new WeakHashMap<>();
    @Nullable
    private ModelPart root;

    /** What a holder's drum turns from, and since when. */
    private record Drum(int turns, float from, long since) {
        private float angle(long now) {
            return Mth.lerp(Math.min(1f, (now - since) / HALF_TURN), from, turns * 180f);
        }
    }

    InjectorItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("drum", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -2.5f, 0, 5, 5, 1), PartPose.offset(2.5f, 2.25f, 0));
        root.addOrReplaceChild("frame", CubeListBuilder.create().texOffs(12, 0).addBox(1, 1, -8, 3, 1, 8).texOffs(0, 10).addBox(1, 1, 1, 3, 1, 3)
                .texOffs(0, 14).addBox(1, 2, 3, 3, 2, 1), PartPose.ZERO);
        root.addOrReplaceChild("left", CubeListBuilder.create().texOffs(0, 6).addBox(0, -1, 0, 4, 1, 1), PartPose.offset(2.5f, 1, -8));
        root.addOrReplaceChild("right", CubeListBuilder.create().texOffs(0, 6).addBox(0, -1, -1, 4, 1, 1), PartPose.offset(2.5f, 1, -8));
        root.addOrReplaceChild("left_tip", CubeListBuilder.create().texOffs(0, 8).addBox(0, -1, 0, 3, 1, 1), PartPose.offset(6, 1, -7.5f));
        root.addOrReplaceChild("right_tip", CubeListBuilder.create().texOffs(0, 8).addBox(0, -1, -1, 3, 1, 1), PartPose.offset(-1, 1, -7.5f));
        root.addOrReplaceChild("catch", CubeListBuilder.create().texOffs(13, 0).addBox(-0.5f, 0, 0.5f, 1, 1, 1), PartPose.offset(2.5f, 0, -6.5f));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void onResourceManagerReload(net.minecraft.server.packs.resources.ResourceManager resources) {
        root = null;
    }

    /** Who draws the bow of this very stack, or null. */
    @Nullable
    private static Player user(ItemStack stack) {
        Minecraft game = Minecraft.getInstance();
        if (game.level != null) {
            for (Player player : game.level.players()) {
                if (player.getMainHandItem() == stack || player.getOffhandItem() == stack) {
                    return player;
                }
            }
        }
        return null;
    }

    private float drumAngle(ItemStack stack, @Nullable Player holder) {
        int turns = InjectorItem.turns(stack);
        if (holder == null) {
            return turns * 180f;
        }
        long now = Util.getMillis();
        Drum drum = drums.get(holder);
        if (drum == null || Math.abs(turns - drum.turns()) > 1) {
            drum = new Drum(turns, turns * 180f, now);
        } else if (drum.turns() != turns) {
            drum = new Drum(turns, drum.angle(now), now);
        }
        drums.put(holder, drum);
        return drum.angle(now);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (root == null) {
            EntityModelSet models = Minecraft.getInstance().getEntityModels();
            root = models.bakeLayer(LAYER);
        }
        Player holder = user(stack);
        float pull = 0;
        if (holder != null && holder.isUsingItem() && holder.getUseItem() == stack) {
            pull = InjectorItem.pull(holder.getTicksUsingItem() + Minecraft.getInstance().getFrameTime());
        }
        root.getChild("drum").zRot = drumAngle(stack, holder) * Mth.DEG_TO_RAD;
        root.getChild("left").yRot = -pull * BEND;
        root.getChild("right").yRot = pull * BEND + Mth.PI;
        root.getChild("left_tip").yRot = -TIP_REST - pull * TIP_BEND;
        root.getChild("right_tip").yRot = Mth.PI + TIP_REST + pull * TIP_BEND;
        root.getChild("catch").z = -6.5f + 5 * pull;

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(0.38, -0.1, 0.38);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        pose.pushPose();
        pose.scale(2, 2, 2);
        VertexConsumer to = net.minecraft.client.renderer.entity.ItemRenderer.getFoilBufferDirect(buffers, RenderType.entityCutoutNoCull(TEXTURE), true, stack.hasFoil());
        root.render(pose, to, light, overlay);
        pose.popPose();
        string(pose, buffers, pull);
        pose.popPose();
    }

    /** The bow's string, from tip to tip by the catch. */
    private static void string(PoseStack pose, MultiBufferSource buffers, float pull) {
        VertexConsumer to = buffers.getBuffer(RenderType.lines());
        float y = 0.0625f;
        float z = -0.6875f;
        line(to, pose, -0.4f + pull * 0.25f, y, z + pull * 0.125f, 0.325f, y, z + pull * 0.65f);
        line(to, pose, 0.325f, y, z + pull * 0.65f, 1.05f - pull * 0.25f, y, z + pull * 0.125f);
    }

    private static void line(VertexConsumer to, PoseStack pose, float x, float y, float z, float toX, float toY, float toZ) {
        Matrix4f at = pose.last().pose();
        Matrix3f turned = pose.last().normal();
        float length = Mth.sqrt((toX - x) * (toX - x) + (toY - y) * (toY - y) + (toZ - z) * (toZ - z));
        float nx = (toX - x) / length;
        float ny = (toY - y) / length;
        float nz = (toZ - z) / length;
        to.vertex(at, x, y, z).color(STRING >> 16 & 255, STRING >> 8 & 255, STRING & 255, 255).normal(turned, nx, ny, nz).endVertex();
        to.vertex(at, toX, toY, toZ).color(STRING >> 16 & 255, STRING >> 8 & 255, STRING & 255, 255).normal(turned, nx, ny, nz).endVertex();
    }
}
