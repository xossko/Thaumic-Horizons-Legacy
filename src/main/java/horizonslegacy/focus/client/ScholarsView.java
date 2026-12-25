package horizonslegacy.focus.client;

import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.focus.lens.Lens;
import horizonslegacy.focus.lens.LensScan;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.node.AuraNode;
import thaumiclegacy.api.node.NodeModifier;
import thaumiclegacy.api.research.ScanService.Scan;

/** The scholar's lens: the name of what one looks at, its aspects once it has been scanned, and the scan of it by looking alone. */
final class ScholarsView {
    private static final int IN_A_ROW = 5;
    private static final int STEP = 18;
    private static final double BLOCK_REACH = 5;
    @Nullable
    private static Scan target;
    /** The aura node looked at, asked for anew each tick. */
    @Nullable
    private static AuraNode node;
    private static boolean known;
    private static int looked;
    /** What the last scan was of: looking on at something that cannot be scanned yet does not try again and again. */
    @Nullable
    private static Scan tried;

    private ScholarsView() {
    }

    static void tick(@Nullable LocalPlayer player, boolean worn) {
        Scan now = worn && player != null && player.isAlive() ? ThaumicLegacyApi.scans().target(player) : null;
        if (now == null) {
            target = null;
            node = null;
            tried = null;
            looked = 0;
            return;
        }
        if (!now.same(target)) {
            looked = 0;
            tried = null;
        }
        target = now;
        node = node(player, now);
        known = ThaumicLegacyApi.scans().scanned(player, now);
        if (known || now.same(tried)) {
            return;
        }
        ThaumicLegacyApi.scans().runes(player);
        looked++;
        if (looked % 3 == 0) {
            SoundEvent tick = BuiltInRegistries.SOUND_EVENT.get(LegacyIds.Sounds.CAMERATICKS);
            if (tick != null) {
                player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), tick, SoundSource.PLAYERS, 0.2f, 0.45f + player.getRandom().nextFloat() * 0.1f, false);
            }
        }
        if (looked >= LensScan.TICKS) {
            looked = 0;
            tried = now;
            HorizonsNetwork.toServer(new LensScan.Done());
        }
    }

    /** The node that is the target; none when a creature or a thing stands before it. */
    @Nullable
    private static AuraNode node(LocalPlayer player, Scan target) {
        if (!(player.pick(BLOCK_REACH, 1f, true) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !target.name().equals(player.level().getBlockState(hit.getBlockPos()).getBlock().getName())) {
            return null;
        }
        return ThaumicLegacyApi.nodes().at(player.level(), hit.getBlockPos());
    }

    /** A node's name says its type and modifier too. */
    private static Component title(Scan target) {
        if (node == null) {
            return target.name();
        }
        MutableComponent kind = Component.translatable(node.type().langKey());
        if (node.modifier() != NodeModifier.NONE) {
            kind.append(", ").append(Component.translatable(node.modifier().langKey()));
        }
        return target.name().copy().append(" (").append(kind).append(")");
    }

    /** What a thing teaches; of a node what it holds now. */
    private static AspectList shown(Scan target) {
        if (node == null) {
            return target.aspects();
        }
        AspectList held = new AspectList();
        for (Aspect aspect : node.order()) {
            if (node.current(aspect) > 0) {
                held.add(aspect, node.current(aspect));
            }
        }
        return held;
    }

    static void draw(ForgeGui gui, GuiGraphics graphics, float partial, int width, int height) {
        if (target == null || LensView.worn() != Lens.SCHOLARS) {
            return;
        }
        if (known) {
            AspectList aspects = shown(target);
            List<Aspect> all = aspects.aspects();
            for (int i = 0; i < all.size(); i++) {
                int row = i / IN_A_ROW;
                int inRow = Math.min(IN_A_ROW, all.size() - row * IN_A_ROW);
                ThaumicLegacyApi.clientAspects().draw(graphics, all.get(i), width / 2 - STEP * inRow / 2 + STEP * (i % IN_A_ROW), height / 2 + 16 + row * STEP,
                        aspects.get(all.get(i)));
            }
        }
        graphics.drawCenteredString(Minecraft.getInstance().font, title(target), width / 2, height / 2 - 16, 0xFFFFFF);
    }
}
