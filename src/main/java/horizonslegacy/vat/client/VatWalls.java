package horizonslegacy.vat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.vat.VatSpot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import thaumiclegacy.api.ThaumicLegacyApi;

/**
 * A vat's liquid and glass, drawn over what floats in it and without hiding what glows there. Of each side only the outer face is seen, as
 * in Thaumic Horizons, so nothing needs sorting and one who is inside looks out freely. Drawn in a stage of the level: the block entities'
 * own buffers may be gathered by kind (Oculus does so without shaders too), which puts the colour of the liquid over the glass.
 */
final class VatWalls {
    private static final ResourceLocation WHITE = new ResourceLocation("textures/misc/white.png");
    private static final ResourceLocation WATER = new ResourceLocation("block/water_still");
    private static final List<Direction> SIDES = List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);
    private static final int LIGHT = LightTexture.pack(15, 0);
    /** From the vat's axis to the glass and to the liquid. */
    private static final float GLASS = 1.5f;
    private static final float LIQUID = 1.25f;
    private static final int ROWS = 2;

    private record Pane(ResourceLocation model, int x, int row, int z) {
    }

    private static final List<Pane> PANES = panes();
    /** The lids of the vats this frame shows. */
    private static final Set<BlockPos> LIDS = new HashSet<>();

    private VatWalls() {
    }

    /** The walls of this vat are to follow what is in it. */
    static void follow(BlockPos lid) {
        LIDS.add(lid);
    }

    static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || LIDS.isEmpty()) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        ThaumicLegacyApi.clientLook().drawEffects(event, (pose, buffers) -> {
            LIDS.stream().sorted(Comparator.comparingDouble((BlockPos lid) -> -lid.distToCenterSqr(eye))).forEach(lid -> {
                pose.pushPose();
                pose.translate(lid.getX() - eye.x, lid.getY() - eye.y, lid.getZ() - eye.z);
                render(lid, eye, pose, buffers);
                pose.popPose();
            });
            LIDS.clear();
        });
    }

    private static List<Pane> panes() {
        List<Pane> panes = new ArrayList<>();
        for (VatSpot spot : VatSpot.values()) {
            for (Half half : spot == VatSpot.CENTER ? new Half[0] : Half.values()) {
                panes.add(new Pane(HorizonsLegacy.id("block/part/vat_glass_" + half.getSerializedName() + "_" + spot.getSerializedName()), spot.x, half == Half.TOP ? -1 : -2, spot.z));
            }
        }
        return List.copyOf(panes);
    }

    static void register(ModelEvent.RegisterAdditional event) {
        PANES.forEach(pane -> event.register(pane.model()));
    }

    /** Whether the camera is on the outer side of a wall so far from the axis. */
    private static boolean seen(Direction side, Vec3 fromAxis, float distance) {
        return fromAxis.x * side.getStepX() + fromAxis.z * side.getStepZ() > distance;
    }

    /** In the pose of the lid's block. */
    private static void render(BlockPos lid, Vec3 eye, PoseStack pose, MultiBufferSource buffers) {
        Vec3 fromAxis = eye.subtract(lid.getX() + 0.5, lid.getY(), lid.getZ() + 0.5);
        List<Direction> liquid = SIDES.stream().filter(side -> seen(side, fromAxis, LIQUID)).toList();
        List<Direction> glass = SIDES.stream().filter(side -> seen(side, fromAxis, GLASS)).toList();
        if (!liquid.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5, -ROWS, 0.5);
            Matrix4f at = pose.last().pose();
            // the colour first, then the ripples of water on it
            VertexConsumer plain = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(WHITE, false));
            liquid.forEach(side -> wall(plain, at, side, -LIQUID, LIQUID, 0, ROWS, 0, 1, 0, 1, 26, 38, 235, 153));
            TextureAtlasSprite water = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(WATER);
            VertexConsumer ripples = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(InventoryMenu.BLOCK_ATLAS, false));
            for (Direction side : liquid) {
                for (int column = -1; column <= 1; column++) {
                    float left = Math.max(-LIQUID, column - 0.5f);
                    float right = Math.min(LIQUID, column + 0.5f);
                    float u0 = water.getU((left - column + 0.5f) * 16);
                    float u1 = water.getU((right - column + 0.5f) * 16);
                    for (int row = 0; row < ROWS; row++) {
                        wall(ripples, at, side, left, right, row, row + 1, u0, u1, water.getV1(), water.getV0(), 101, 140, 255, 64);
                    }
                }
            }
            pose.popPose();
        }
        if (!glass.isEmpty()) {
            VertexConsumer panes = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(InventoryMenu.BLOCK_ATLAS, false));
            for (Pane pane : PANES) {
                pose.pushPose();
                pose.translate(pane.x(), pane.row(), pane.z());
                Quads.clear(pane.model(), pose, panes, 1f, 1f, 1f, 0.75f, LIGHT, glass::contains);
                pose.popPose();
            }
        }
    }

    /** A piece of a wall of the liquid, from left to right along it. */
    private static void wall(VertexConsumer to, Matrix4f at, Direction side, float left, float right, float low, float high, float u0, float u1, float v0, float v1,
            int red, int green, int blue, int alpha) {
        corner(to, at, side, left, low, u0, v0, red, green, blue, alpha);
        corner(to, at, side, right, low, u1, v0, red, green, blue, alpha);
        corner(to, at, side, right, high, u1, v1, red, green, blue, alpha);
        corner(to, at, side, left, high, u0, v1, red, green, blue, alpha);
    }

    private static void corner(VertexConsumer to, Matrix4f at, Direction side, float along, float y, float u, float v, int red, int green, int blue, int alpha) {
        boolean alongZ = side.getAxis() == Direction.Axis.X;
        to.vertex(at, alongZ ? side.getStepX() * LIQUID : along, y, alongZ ? along : side.getStepZ() * LIQUID).color(red, green, blue, alpha).uv(u, v).uv2(LIGHT).endVertex();
    }
}
