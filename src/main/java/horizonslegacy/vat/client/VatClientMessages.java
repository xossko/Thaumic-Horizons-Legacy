package horizonslegacy.vat.client;

import horizonslegacy.vat.CreatureInfusions;
import horizonslegacy.vat.CreatureTraitsMessage;
import horizonslegacy.vat.SelfInfusions;
import horizonslegacy.vat.SelfTraitsMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.LegacyTextures;
import thaumiclegacy.api.fx.EffectParticle;

/** What the server tells of the infused, shown on this client; and what common code shows there. */
public final class VatClientMessages {
    /** The sheet has eight pictures a row and a column; the first rows are sparks, a picture for each tick of their life. */
    private static final int SHEET = 8;
    private static final int SPARKS = 3;
    private static final int SPARK_FRAMES = 8;

    private VatClientMessages() {
    }

    public static void traits(CreatureTraitsMessage message) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(message.creature()) instanceof LivingEntity creature) {
            CreatureInfusions infusions = CreatureInfusions.of(creature);
            if (infusions != null) {
                infusions.show(message.traits());
            }
        }
    }

    /** The pale crooked spark behind an item that a bearer of item vacuum draws; a picture of Thaumcraft's second sheet of particles. */
    public static void vacuumSpark(Level level, Vec3 at) {
        if (level instanceof ClientLevel shown) {
            int row = shown.random.nextInt(SPARKS);
            int life = SPARK_FRAMES - shown.random.nextInt(4);
            new EffectParticle(shown, at.x, at.y, at.z, LegacyTextures.PARTICLES2, true).cells(SHEET, SHEET, row * SHEET, SPARK_FRAMES, 1).colour(0x404040).size(1, 1).life(life).show();
        }
    }

    public static void wake() {
        VatView.wake();
    }

    public static void traits(SelfTraitsMessage message) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(message.player()) instanceof Player player) {
            SelfInfusions infusions = SelfInfusions.of(player);
            if (infusions != null) {
                infusions.show(message);
            }
        }
    }
}
