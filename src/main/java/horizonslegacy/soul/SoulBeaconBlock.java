package horizonslegacy.soul;

import horizonslegacy.core.Effects;
import horizonslegacy.core.MachineBlock;
import horizonslegacy.vat.SoulLink;
import horizonslegacy.vat.VatSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.LegacyIds;

/** The soul beacon: a click binds a player's soul to it, and to the vat it stands on (Thaumic Horizons' BlockSoulBeacon). */
public class SoulBeaconBlock extends MachineBlock {
    public SoulBeaconBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SoulBeaconBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            GlobalPos beacon = GlobalPos.of(level.dimension(), pos.immutable());
            if (beacon.equals(SoulLink.get(player))) {
                return InteractionResult.CONSUME; // bound to it already, or still holding the button
            }
            SoulLink.set(player, beacon);
            player.displayClientMessage(Component.translatable("message.horizonslegacy.soul_beacon_set").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
            Effects.arc(level, hand(player, hand), Vec3.atLowerCornerWithOffset(pos, 0.5, 0.75, 0.5), 0.05f, 1f, 0.05f, 0.5f);
            VatSounds.play(level, pos, LegacyIds.Sounds.ZAP, SoundSource.BLOCKS, 1f, 1f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Where a hand is held out: an arc from there crosses nobody's own view. */
    private static Vec3 hand(Player player, InteractionHand hand) {
        float right = hand == InteractionHand.MAIN_HAND == (player.getMainArm() == HumanoidArm.RIGHT) ? 0.35f : -0.35f;
        return player.position().add(0, player.getBbHeight() * 0.6, 0).add(Vec3.directionFromRotation(0f, player.getYRot()).scale(0.4))
                .add(Vec3.directionFromRotation(0f, player.getYRot() + 90f).scale(right));
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1f;
    }
}
