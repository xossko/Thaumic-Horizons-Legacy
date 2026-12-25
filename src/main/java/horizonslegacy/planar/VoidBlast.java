package horizonslegacy.planar;

import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.planar.client.VoidClouds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * A blast where a hole in the world opens or closes: it hurts, throws and sounds like any other of its power and breaks nothing. This
 * message shows it to the clients near by, as clouds of the void instead of smoke.
 */
public record VoidBlast(Vec3 centre, float power) {
    private static final double SEEN_FROM = 64;

    static void at(ServerLevel level, Vec3 centre, float power) {
        Explosion blast = new Explosion(level, null, null, null, centre.x, centre.y, centre.z, power, false, Explosion.BlockInteraction.KEEP);
        if (ForgeEventFactory.onExplosionStart(level, blast)) {
            return;
        }
        blast.explode();
        for (Player player : blast.getHitPlayers().keySet()) {
            player.hurtMarked = true; // tells the player's client how it is thrown
        }
        float pitch = (1 + (level.random.nextFloat() - level.random.nextFloat()) * 0.2f) * 0.7f;
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4, pitch);
        HorizonsNetwork.near(level, centre, SEEN_FROM, new VoidBlast(centre, power));
    }

    void write(FriendlyByteBuf out) {
        out.writeDouble(centre.x);
        out.writeDouble(centre.y);
        out.writeDouble(centre.z);
        out.writeFloat(power);
    }

    static VoidBlast read(FriendlyByteBuf in) {
        return new VoidBlast(new Vec3(in.readDouble(), in.readDouble(), in.readDouble()), in.readFloat());
    }

    void receive() {
        VoidClouds.show(this);
    }
}
