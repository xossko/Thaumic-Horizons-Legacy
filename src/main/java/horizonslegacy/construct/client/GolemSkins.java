package horizonslegacy.construct.client;

import com.mojang.blaze3d.platform.NativeImage;
import horizonslegacy.HorizonsLegacy;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.client.model.data.ModelData;

/**
 * The skins of animated golems, put together at run time from the six faces of the block each is made of (Thaumic Horizons'
 * GolemTHTexture). Render thread.
 */
final class GolemSkins {
    private static final int SIZE = 128;
    private static final int MOST = 256;
    private static final ResourceLocation VOID = HorizonsLegacy.id("textures/models/golem_void.png");

    /** A box of the golem's model: where it is unfolded on the skin, its width, height and depth. */
    private record Box(int u, int v, int w, int h, int d) {
    }

    /** Head, body, hips, an arm, a leg. */
    private static final List<Box> BOXES = List.of(new Box(0, 0, 8, 9, 8), new Box(0, 40, 16, 12, 11), new Box(0, 70, 9, 5, 6), new Box(60, 21, 4, 25, 6),
            new Box(37, 0, 6, 16, 5));
    /** An eye, 2 x 2, as alpha, blue, green and red; where the two are. */
    private static final int[] EYE = {0xFF000000, 0xFF0B0607, 0xFF0D0709, 0xFF1A1012};
    private static final int[] EYES_X = {9, 13};
    private static final int EYES_Y = 12;

    private static final Map<BlockState, ResourceLocation> SKINS = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<BlockState, ResourceLocation> eldest) {
            if (size() > MOST) {
                Minecraft.getInstance().getTextureManager().release(eldest.getValue());
                return true;
            }
            return false;
        }
    };
    private static int made;

    private GolemSkins() {
    }

    /** The skin of a golem made of that block; air is the void. */
    static ResourceLocation of(BlockState body) {
        return body.isAir() ? VOID : SKINS.computeIfAbsent(body, GolemSkins::make);
    }

    /** The blocks look different now: the skins are made anew when they are next seen. */
    static void forget() {
        SKINS.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        SKINS.clear();
    }

    private static ResourceLocation make(BlockState body) {
        NativeImage skin = new NativeImage(SIZE, SIZE, true);
        Direction front = front(body);
        Picture ahead = Picture.of(body, front);
        Picture behind = Picture.of(body, front.getOpposite());
        Picture right = Picture.of(body, front.getClockWise());
        Picture left = Picture.of(body, front.getCounterClockWise());
        Picture above = Picture.of(body, Direction.UP);
        Picture below = Picture.of(body, Direction.DOWN);
        for (Box box : BOXES) {
            int side = box.v + box.d;
            above.paint(skin, box.u + box.d, box.v, box.w, box.d);
            below.paint(skin, box.u + box.d + box.w, box.v, box.w, box.d);
            right.paint(skin, box.u, side, box.d, box.h);
            ahead.paint(skin, box.u + box.d, side, box.w, box.h);
            left.paint(skin, box.u + box.d + box.w, side, box.d, box.h);
            behind.paint(skin, box.u + 2 * box.d + box.w, side, box.w, box.h);
        }
        for (int x : EYES_X) {
            for (int i = 0; i < EYE.length; i++) {
                skin.setPixelRGBA(x + i % 2, EYES_Y + i / 2, EYE[i]);
            }
        }
        ResourceLocation id = HorizonsLegacy.id("golem_skin/" + made++);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(skin));
        return id;
    }

    /** The side of the block the golem carries before it: a block with a face of its own shows that. */
    private static Direction front(BlockState body) {
        if (body.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return body.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }
        if (body.hasProperty(BlockStateProperties.FACING) && body.getValue(BlockStateProperties.FACING).getAxis().isHorizontal()) {
            return body.getValue(BlockStateProperties.FACING);
        }
        return Direction.WEST;
    }

    /** One side of a block as it is seen from there, cut to what the block covers; colours are premultiplied and run from 0 to 1. */
    private static final class Picture {
        private static final int LEAST = 16;
        private static final int LARGEST = 64;
        /** A side is seen on what is turned to it at least so far. */
        private static final float TURNED = 0.3f;
        /** Within the numbers of a baked quad: the corners' distance and the place of the texture's coordinates. */
        private static final int CORNER = 8;
        private static final int UV = 4;

        private final int size;
        private final float[][] pixels;
        private int left = Integer.MAX_VALUE;
        private int top = Integer.MAX_VALUE;
        private int right = -1;
        private int bottom = -1;

        private Picture(int size) {
            this.size = size;
            this.pixels = new float[size * size][4];
        }

        static Picture of(BlockState state, Direction side) {
            BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
            List<Pane> panes = new ArrayList<>();
            for (BakedQuad quad : quads(model, state, side)) {
                panes.add(new Pane(quad, side));
            }
            for (BakedQuad quad : quads(model, state, null)) {
                Pane pane = new Pane(quad, side);
                if (pane.turned > TURNED) {
                    panes.add(pane);
                }
            }
            panes.removeIf(pane -> Math.abs(pane.area) < 1.0E-4f);
            panes.sort(Comparator.comparingDouble(pane -> pane.near)); // the nearest last, over the others
            if (panes.isEmpty()) {
                return ofSprite(model.getParticleIcon(ModelData.EMPTY));
            }
            int size = panes.stream().mapToInt(pane -> pane.sprite.contents().width()).max().orElse(LEAST);
            Picture picture = new Picture(Math.min(Math.max(size, LEAST), LARGEST));
            panes.forEach(pane -> picture.lay(pane, state));
            return picture.right < 0 ? ofSprite(model.getParticleIcon(ModelData.EMPTY)) : picture;
        }

        private static List<BakedQuad> quads(BakedModel model, BlockState state, @Nullable Direction side) {
            return model.getQuads(state, side, RandomSource.create(42), ModelData.EMPTY, null);
        }

        /** The whole of a sprite, for a block whose model shows nothing on a side. */
        private static Picture ofSprite(TextureAtlasSprite sprite) {
            Picture picture = new Picture(Math.min(Math.max(sprite.contents().width(), LEAST), LARGEST));
            for (int y = 0; y < picture.size; y++) {
                for (int x = 0; x < picture.size; x++) {
                    picture.put(x, y, colour(sprite, (x + 0.5f) / picture.size, (y + 0.5f) / picture.size), 0xFFFFFF);
                }
            }
            return picture;
        }

        private void lay(Pane pane, BlockState state) {
            int tint = pane.tint < 0 ? 0xFFFFFF : Minecraft.getInstance().getBlockColors().getColor(state, null, null, pane.tint);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    float[] at = pane.at((x + 0.5f) / size, (y + 0.5f) / size);
                    if (at != null) {
                        put(x, y, colour(pane.sprite, at[0], at[1]), tint);
                    }
                }
            }
        }

        /** A sprite's pixel, by parts of its width and height, as alpha, blue, green and red. */
        private static int colour(TextureAtlasSprite sprite, float u, float v) {
            int width = sprite.contents().width();
            int height = sprite.contents().height();
            return sprite.getPixelRGBA(0, Math.min(Math.max((int) (u * width), 0), width - 1), Math.min(Math.max((int) (v * height), 0), height - 1));
        }

        /** Over what is there. */
        private void put(int x, int y, int abgr, int tint) {
            float[] pixel = pixels[y * size + x];
            float alpha = (abgr >>> 24) / 255f;
            for (int i = 0; i < 3; i++) {
                float part = (abgr >> 8 * i & 0xFF) / 255f * ((tint >> 16 - 8 * i & 0xFF) / 255f);
                pixel[i] = part * alpha + pixel[i] * (1 - alpha);
            }
            pixel[3] = alpha + pixel[3] * (1 - alpha);
            left = Math.min(left, x);
            right = Math.max(right, x);
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }

        /** Fills a rectangle of the skin with it: each pixel takes the mean of what falls into it. */
        void paint(NativeImage skin, int x0, int y0, int width, int height) {
            float across = (float) (right + 1 - left) / width;
            float down = (float) (bottom + 1 - top) / height;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    skin.setPixelRGBA(x0 + x, y0 + y, mean(left + x * across, top + y * down, across, down));
                }
            }
        }

        private int mean(float x0, float y0, float width, float height) {
            float[] sum = new float[4];
            for (int y = (int) y0; y < Math.min(size, y0 + height); y++) {
                float down = Math.min(y + 1, y0 + height) - Math.max(y, y0);
                for (int x = (int) x0; x < Math.min(size, x0 + width); x++) {
                    float share = down * (Math.min(x + 1, x0 + width) - Math.max(x, x0));
                    for (int i = 0; i < 4; i++) {
                        sum[i] += share * pixels[y * size + x][i];
                    }
                }
            }
            if (sum[3] <= 0) {
                return 0;
            }
            int abgr = Math.round(255 * Math.min(1, sum[3] / (width * height))) << 24;
            for (int i = 0; i < 3; i++) {
                abgr |= Math.round(255 * Math.min(1, sum[i] / sum[3])) << 8 * i;
            }
            return abgr;
        }

        /** A quad of the model laid flat on the picture: x to the right, y down, both from 0 to 1. */
        private static final class Pane {
            final TextureAtlasSprite sprite;
            final int tint;
            /** How far it is turned to the side, how near to it, and twice the area it takes of the picture. */
            final float turned;
            final float near;
            final float area;
            /** Three corners: the second, and those beside it. */
            private final float[] corner;
            private final float[] along;
            private final float[] beside;

            Pane(BakedQuad quad, Direction side) {
                int[] numbers = quad.getVertices();
                this.sprite = quad.getSprite();
                this.tint = quad.getTintIndex();
                float[] first = flat(numbers, 0, side);
                this.corner = flat(numbers, 1, side);
                float[] third = flat(numbers, 2, side);
                this.along = minus(third, corner);
                this.beside = minus(first, corner);
                this.near = (first[2] + third[2]) / 2;
                this.area = along[0] * beside[1] - along[1] * beside[0];
                // seen from the side its corners run against the clock, with y down
                float a = along[1] * beside[2] - along[2] * beside[1];
                float b = along[2] * beside[0] - along[0] * beside[2];
                this.turned = -area / (float) Math.sqrt(a * a + b * b + area * area);
            }

            /** The corner as x, y, nearness, and its place in the sprite. */
            private float[] flat(int[] numbers, int index, Direction side) {
                int at = index * CORNER;
                float x = Float.intBitsToFloat(numbers[at]);
                float y = Float.intBitsToFloat(numbers[at + 1]);
                float z = Float.intBitsToFloat(numbers[at + 2]);
                float u = (Float.intBitsToFloat(numbers[at + UV]) - sprite.getU0()) / (sprite.getU1() - sprite.getU0());
                float v = (Float.intBitsToFloat(numbers[at + UV + 1]) - sprite.getV0()) / (sprite.getV1() - sprite.getV0());
                return switch (side) {
                    case NORTH -> new float[] {1 - x, 1 - y, -z, u, v};
                    case SOUTH -> new float[] {x, 1 - y, z, u, v};
                    case WEST -> new float[] {z, 1 - y, -x, u, v};
                    case EAST -> new float[] {1 - z, 1 - y, x, u, v};
                    case UP -> new float[] {x, z, y, u, v};
                    case DOWN -> new float[] {x, 1 - z, -y, u, v};
                };
            }

            private static float[] minus(float[] a, float[] b) {
                float[] out = new float[a.length];
                for (int i = 0; i < a.length; i++) {
                    out[i] = a[i] - b[i];
                }
                return out;
            }

            /** The place in the sprite of a point of the picture; null outside the quad. */
            @Nullable
            float[] at(float x, float y) {
                float dx = x - corner[0];
                float dy = y - corner[1];
                float s = (dx * beside[1] - dy * beside[0]) / area;
                float t = (along[0] * dy - along[1] * dx) / area;
                if (s < 0 || s > 1 || t < 0 || t > 1) {
                    return null;
                }
                return new float[] {corner[3] + s * along[3] + t * beside[3], corner[4] + s * along[4] + t * beside[4]};
            }
        }
    }
}
