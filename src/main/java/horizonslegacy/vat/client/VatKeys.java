package horizonslegacy.vat.client;

import com.mojang.blaze3d.platform.InputConstants;
import horizonslegacy.core.HorizonsNetwork;
import horizonslegacy.recipe.SelfTrait;
import horizonslegacy.vat.BodyKeyMessage;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import org.lwjgl.glfw.GLFW;

/** The keys of an infused body: its fingers open, its climbing and its skin turn on and off. */
final class VatKeys {
    private static final Map<SelfTrait, KeyMapping> KEYS = Map.of(SelfTrait.MORPHIC_FINGERS, key(SelfTrait.MORPHIC_FINGERS, GLFW.GLFW_KEY_M),
            SelfTrait.SPIDER_CLIMB, key(SelfTrait.SPIDER_CLIMB, GLFW.GLFW_KEY_C), SelfTrait.CHAMELEON_SKIN, key(SelfTrait.CHAMELEON_SKIN, GLFW.GLFW_KEY_X));

    private VatKeys() {
    }

    private static KeyMapping key(SelfTrait trait, int standard) {
        return new KeyMapping("key.horizonslegacy." + trait.id(), KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, standard, "key.categories.horizonslegacy");
    }

    static void register(RegisterKeyMappingsEvent event) {
        for (SelfTrait trait : SelfTrait.values()) {
            if (KEYS.containsKey(trait)) {
                event.register(KEYS.get(trait));
            }
        }
    }

    /** Only the pressing is told; whether the body has the infusion is for the server to say. */
    static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            KEYS.forEach((trait, key) -> {
                while (key.consumeClick()) {
                    HorizonsNetwork.toServer(new BodyKeyMessage(trait));
                }
            });
        }
    }
}
