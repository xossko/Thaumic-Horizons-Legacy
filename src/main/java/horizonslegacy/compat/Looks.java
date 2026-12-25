package horizonslegacy.compat;

import horizonslegacy.construct.AnimatedGolem;
import horizonslegacy.construct.DynamoBlockEntity;
import horizonslegacy.focus.lens.WornLens;
import horizonslegacy.planar.KeystoneReceptacleBlockEntity;
import horizonslegacy.planar.PlanarKeystoneItem;
import horizonslegacy.planar.PlanarVortexBlockEntity;
import horizonslegacy.planar.RecombinatorBlockEntity;
import horizonslegacy.planar.TransductionAmplifierBlockEntity;
import horizonslegacy.planar.VortexAttenuatorBlockEntity;
import horizonslegacy.planar.plane.PocketPlane;
import horizonslegacy.planar.plane.PocketPlanes;
import horizonslegacy.recipe.CreatureTrait;
import horizonslegacy.recipe.SelfTrait;
import horizonslegacy.soul.InspiratronBlockEntity;
import horizonslegacy.soul.SoulBeaconBlockEntity;
import horizonslegacy.soul.SoulSieveBlockEntity;
import horizonslegacy.soul.SoulforgeBlockEntity;
import horizonslegacy.vat.CreatureInfusions;
import horizonslegacy.vat.SeroconverterBlockEntity;
import horizonslegacy.vat.SoulLink;
import horizonslegacy.vat.VatBlockEntity;
import horizonslegacy.vat.VatPartBlockEntity;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.registries.ForgeRegistries;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.aspect.AspectList;

/** What a look at one of this mod's blocks or creatures tells, for mods that show it. Server side. Essentia is left to the goggles. */
public final class Looks {
    private Looks() {
    }

    /** The lines on a block, as this player would read them; none when it has nothing to say. */
    public static List<Component> of(Player viewer, ServerLevel level, BlockEntity at) {
        List<Component> lines = new ArrayList<>();
        if (at instanceof VatPartBlockEntity part) {
            vat(lines, part.vat());
        } else if (at instanceof VatBlockEntity vat) {
            vat(lines, vat);
        } else if (at instanceof SeroconverterBlockEntity seroconverter) {
            seroconverter(lines, seroconverter);
        } else if (at instanceof SoulSieveBlockEntity sieve) {
            if (sieve.left() > 0) {
                lines.add(line("sieve", percent(sieve.left(), SoulSieveBlockEntity.SCRAPS)));
            }
        } else if (at instanceof InspiratronBlockEntity inspiratron) {
            if (inspiratron.lines() > 0) {
                lines.add(line("inspiratron", percent(inspiratron.lines(), InspiratronBlockEntity.PAGE)));
            }
        } else if (at instanceof SoulforgeBlockEntity forge) {
            if (forge.souls() > 0) {
                lines.add(line("soulforge", forge.souls(), SoulforgeBlockEntity.MOST_SOULS));
            }
        } else if (at instanceof SoulBeaconBlockEntity) {
            if (GlobalPos.of(level.dimension(), at.getBlockPos()).equals(SoulLink.get(viewer))) {
                lines.add(line("beacon"));
            }
        } else if (at instanceof PlanarVortexBlockEntity vortex) {
            if (!vortex.collapsing()) {
                lines.add(vortex.stable() ? line("vortex.stable") : line("vortex.unstable", vortex.beams(), PlanarVortexBlockEntity.BEAMS));
            }
        } else if (at instanceof VortexAttenuatorBlockEntity attenuator) {
            lines.add(attenuator.target() == null ? running(attenuator.powered()) : line("holds", level.getBlockState(attenuator.target()).getBlock().getName()));
        } else if (at instanceof TransductionAmplifierBlockEntity amplifier) {
            lines.add(running(amplifier.active()));
        } else if (at instanceof RecombinatorBlockEntity recombinator) {
            lines.add(running(recombinator.active()));
        } else if (at instanceof DynamoBlockEntity dynamo) {
            lines.add(running(dynamo.running()));
        } else if (at instanceof KeystoneReceptacleBlockEntity receptacle && !receptacle.keystone().isEmpty()) {
            PocketPlane plane = PocketPlanes.of(level.getServer()).get(PlanarKeystoneItem.plane(receptacle.keystone()));
            if (plane != null) {
                lines.add(line(receptacle.open() ? "receptacle.open" : "receptacle.shut", plane.name()));
            }
        }
        return lines;
    }

    private static void vat(List<Component> lines, @Nullable VatBlockEntity vat) {
        if (vat == null) {
            return;
        }
        LivingEntity subject = vat.subject();
        if (subject != null) {
            lines.add(line("vat.holds", subject.getDisplayName(), Mth.ceil(subject.getHealth()), Mth.ceil(subject.getMaxHealth())));
            traits(lines, infusions(subject), CreatureTrait::displayName);
        }
        switch (vat.mode()) {
            case GROWING -> lines.add(line("vat.growing"));
            case EFFIGY -> lines.add(line("vat.effigy"));
            case INFUSING -> lines.add(line("vat.infusing"));
            case BODY -> {
                lines.add(line("vat.holds", Component.translatable("horizonslegacy.empty_shell"), Mth.ceil(vat.bodyHealth()), (int) VatBlockEntity.BODY_HEALTH));
                traits(lines, vat.bodyTraits(), SelfTrait::displayName);
            }
            case IDLE -> {
            }
        }
    }

    private static void seroconverter(List<Component> lines, SeroconverterBlockEntity seroconverter) {
        AspectList chosen = seroconverter.chosen();
        if (chosen.isEmpty()) {
            return;
        }
        lines.add(ComponentUtils.formatList(chosen.aspects(), aspect -> Component.empty().append(aspect.name()).append(" " + chosen.get(aspect))));
        lines.add(line("seroconverter." + switch (seroconverter.mode()) {
            case OFF -> "off";
            case ONCE -> "once";
            case ALWAYS -> "always";
        }));
    }

    /** The lines on a creature, as this player would read them. */
    public static List<Component> of(Player viewer, Entity entity) {
        List<Component> lines = new ArrayList<>();
        if (entity instanceof AnimatedGolem golem) {
            if (golem.berserk()) {
                lines.add(line("golem.berserk"));
            }
            if (golem.explosive()) {
                lines.add(line("golem.explosive"));
            }
            if (golem.ticksLeft() >= 0) {
                lines.add(line("golem.ticks", StringUtil.formatTickDuration(golem.ticksLeft())));
            }
        } else if (entity instanceof LivingEntity creature) {
            Set<CreatureTrait> traits = infusions(creature);
            if (!traits.isEmpty() && (owns(viewer, creature) || discerns(viewer))) {
                traits(lines, traits, CreatureTrait::displayName);
            }
        }
        return lines;
    }

    /** What a creature was infused with; a player, who may lie in a vat too, has no such infusions. */
    private static Set<CreatureTrait> infusions(LivingEntity creature) {
        CreatureInfusions infusions = CreatureInfusions.of(creature);
        return infusions == null ? Set.of() : infusions.traits();
    }

    /** Whether an infused creature obeys the player. */
    private static boolean owns(Player player, LivingEntity creature) {
        return player.getUUID().equals(CreatureInfusions.of(creature).owner()) || creature instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID());
    }

    /** Whether the player looks through goggles or at a thaumometer. */
    private static boolean discerns(Player player) {
        return !WornLens.gear(player).isEmpty()
                || player.isHolding(stack -> LegacyIds.Items.THAUMOMETER.equals(ForgeRegistries.ITEMS.getKey(stack.getItem())));
    }

    private static <T> void traits(List<Component> lines, Collection<T> traits, Function<T, Component> name) {
        if (!traits.isEmpty()) {
            lines.add(ComponentUtils.formatList(traits, name));
        }
    }

    private static int percent(int part, int whole) {
        return Mth.clamp(part * 100 / whole, 1, 100);
    }

    private static Component running(boolean runs) {
        return line(runs ? "running" : "idle");
    }

    private static Component line(String key, Object... values) {
        return Component.translatable("look.horizonslegacy." + key, values);
    }
}
