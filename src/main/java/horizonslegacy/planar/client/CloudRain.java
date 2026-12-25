package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import horizonslegacy.HorizonsLegacy;
import horizonslegacy.planar.CloudBlock;
import horizonslegacy.planar.CloudBlock.Kind;
import horizonslegacy.planar.CloudBlockEntity;
import horizonslegacy.planar.RainState;
import horizonslegacy.planar.plane.PocketPlanes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import thaumiclegacy.api.ThaumicLegacyApi;

/** The rain under planar clouds, down to the ground, in the colour of each kind (Thaumic Horizons' TileCloudRender). */
final class CloudRain implements BlockEntityRenderer<CloudBlockEntity> {
    private static final ResourceLocation RAIN = HorizonsLegacy.id("textures/environment/rain.png");
    private static final ResourceLocation FIRE = HorizonsLegacy.id("textures/environment/firerain.png");
    private static final ResourceLocation SNOW = new ResourceLocation("textures/environment/snow.png");
    /** How many blocks of rain its picture shows, and how much of it passes in a tick; snow is slower. */
    private static final float TALL = 4;
    private static final float SPEED = 0.2f;
    private static final float SNOW_SPEED = 0.03f;
    private static final int LONG = 1000;
    /** Its drops are half clear in the picture; laid twice, they stand out from the weather's own rain. */
    private static final int LAID = 2;

    // ---- a single cloud: the four sides of its column ----

    @Override
    public void render(CloudBlockEntity cloud, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!RainState.shown()) {
            return;
        }
        int fall = cloud.fall();
        if (fall <= 0) {
            return;
        }
        Level level = cloud.getLevel();
        BlockPos pos = cloud.getBlockPos();
        Kind kind = ((CloudBlock) cloud.getBlockState().getBlock()).kind();
        ResourceLocation picture = picture(level, pos, kind);
        VertexConsumer to = buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(picture, false));
        Matrix4f matrix = pose.last().pose();
        float top = scroll(level, pos, partial, picture);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Direction along = side.getClockWise();
            float x = 0.5f + side.getStepX() * 0.5f;
            float z = 0.5f + side.getStepZ() * 0.5f;
            sheet(matrix, to, x - along.getStepX() * 0.5f, z - along.getStepZ() * 0.5f, x + along.getStepX() * 0.5f, z + along.getStepZ() * 0.5f, 0, 1 - fall,
                    top, colour(kind, picture), 255, kind.glows ? LightTexture.FULL_BRIGHT : light);
        }
    }

    /** A sheet of rain from a height down to another. */
    private static void sheet(Matrix4f matrix, VertexConsumer to, float x0, float z0, float x1, float z1, float top, float bottom, float scroll, int colour,
            int alpha, int light) {
        float end = scroll + (top - bottom) / TALL;
        for (int i = 0; i < LAID; i++) {
            Billboard.corner(matrix, to, x0, bottom, z0, 0, end, colour, alpha, light);
            Billboard.corner(matrix, to, x0, top, z0, 0, scroll, colour, alpha, light);
            Billboard.corner(matrix, to, x1, top, z1, 1, scroll, colour, alpha, light);
            Billboard.corner(matrix, to, x1, bottom, z1, 1, end, colour, alpha, light);
        }
    }

    private static ResourceLocation picture(Level level, BlockPos cloud, Kind kind) {
        if (kind == Kind.PLASMA) {
            return FIRE;
        }
        return level.getBiome(cloud).value().warmEnoughToRain(cloud) ? RAIN : SNOW;
    }

    /** Where in the picture a column begins now: it runs down, each column from a place of its own. */
    private static float scroll(Level level, BlockPos pos, float partial, ResourceLocation picture) {
        float time = Math.floorMod(level.getGameTime() + pos.getX() * 7L + pos.getZ() * 16L, (long) LONG) + partial;
        return 1 - time * (picture.equals(SNOW) ? SNOW_SPEED : SPEED) % 1;
    }

    private static int colour(Kind kind, ResourceLocation picture) {
        if (picture.equals(SNOW)) {
            return 0xFFFFFF;
        }
        return switch (kind) {
            case PLAIN, THUNDER -> 0x2040FF;
            case PLASMA, GLYPH -> 0xFFFFFF;
            case ACID -> 0x20FF40;
            case ALLOY -> 0x404040;
            case TUMOROUS -> 0xFF4020;
            case VIS -> 0xAA40C8;
            case SPORE -> 0xA0FFA0;
            case ANIMUS -> 0xFFE640;
        };
    }

    // ---- the vault of a plane: only the columns round the camera ----

    /** What a client knows of one column near its camera. */
    private static final class Column {
        private int x = Integer.MIN_VALUE;
        private int z;
        /** The vault's lowest cloud over the ground; null when none hangs there. */
        @Nullable
        private BlockPos cloud;
        private int ground;
        @Nullable
        private Kind kind;
    }

    private static final int NEAR = 10;
    /** The columns are kept by the low five bits of their place. */
    private static final int SIDE = 32;
    private static final int COLUMNS_A_TICK = 24;
    private static final Column[] COLUMNS = new Column[SIDE * SIDE];
    private static int next;

    static {
        for (int i = 0; i < COLUMNS.length; i++) {
            COLUMNS[i] = new Column();
        }
    }

    private static Column column(int x, int z) {
        return COLUMNS[(x & SIDE - 1) * SIDE + (z & SIDE - 1)];
    }

    static void forget() {
        for (Column column : COLUMNS) {
            column.x = Integer.MIN_VALUE;
            column.cloud = null;
        }
    }

    /** Looks at a few of the columns round the camera. */
    static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused() || !RainState.shown() || !PocketPlanes.isPocketPlane(level)) {
            return;
        }
        BlockPos eye = minecraft.gameRenderer.getMainCamera().getBlockPosition();
        int wide = 2 * NEAR + 1;
        for (int i = 0; i < COLUMNS_A_TICK; i++) {
            next = (next + 1) % (wide * wide);
            look(level, eye.getX() - NEAR + next % wide, eye.getZ() - NEAR + next / wide);
        }
    }

    private static void look(ClientLevel level, int x, int z) {
        Column column = column(x, z);
        column.x = x;
        column.z = z;
        column.cloud = null;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getMaxBuildHeight() - 1, z);
        BlockPos lowest = null;
        while (pos.getY() > level.getMinBuildHeight()) {
            boolean vault = level.getBlockState(pos).getBlock() instanceof CloudBlock && level.getBlockState(pos).getValue(CloudBlock.VAULT);
            if (vault) {
                lowest = pos.immutable();
            } else if (lowest != null) {
                break;
            }
            pos.move(Direction.DOWN);
        }
        if (lowest != null) {
            int ground = CloudBlockEntity.below(level, lowest).getY();
            if (ground < lowest.getY()) {
                column.cloud = lowest;
                column.ground = ground;
                column.kind = ((CloudBlock) level.getBlockState(lowest).getBlock()).kind();
            }
        }
    }

    static void draw(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || level == null || !RainState.shown() || !PocketPlanes.isPocketPlane(level)) {
            return;
        }
        ThaumicLegacyApi.clientLook().drawEffects(event, (pose, buffers) -> columns(level, pose, buffers, event.getCamera().getPosition(), event.getPartialTick()));
    }

    private static void columns(ClientLevel level, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float partial) {
        int middleX = Mth.floor(eye.x);
        int middleZ = Mth.floor(eye.z);
        Matrix4f matrix = pose.last().pose();
        for (int x = middleX - NEAR; x <= middleX + NEAR; x++) {
            for (int z = middleZ - NEAR; z <= middleZ + NEAR; z++) {
                Column column = column(x, z);
                if (column.cloud == null || column.kind == null || column.x != x || column.z != z) {
                    continue;
                }
                double wayX = x + 0.5 - eye.x;
                double wayZ = z + 0.5 - eye.z;
                double far = Math.sqrt(wayX * wayX + wayZ * wayZ);
                if (far > NEAR || far < 0.05) {
                    continue;
                }
                double top = Math.min(column.cloud.getY(), eye.y + NEAR);
                double bottom = Math.max(column.ground + 1, eye.y - NEAR);
                if (top <= bottom) {
                    continue;
                }
                // a sheet across the way to it, as the game's own rain
                float acrossX = (float) (-wayZ / far * 0.5);
                float acrossZ = (float) (wayX / far * 0.5);
                ResourceLocation picture = picture(level, column.cloud, column.kind);
                float scroll = scroll(level, column.cloud, partial, picture) + (float) ((column.cloud.getY() - top) / TALL % 1);
                int alpha = (int) (255 * Math.min(1, 1.2 - far / NEAR));
                int light = column.kind.glows ? LightTexture.FULL_BRIGHT
                        : LevelRenderer.getLightColor(level, BlockPos.containing(x, Mth.clamp(eye.y, bottom, top), z));
                sheet(matrix, buffers.getBuffer(ThaumicLegacyApi.clientLook().effectType(picture, false)), (float) wayX - acrossX, (float) wayZ - acrossZ,
                        (float) wayX + acrossX, (float) wayZ + acrossZ, (float) (top - eye.y), (float) (bottom - eye.y), scroll,
                        colour(column.kind, picture), alpha, light);
            }
        }
    }
}
