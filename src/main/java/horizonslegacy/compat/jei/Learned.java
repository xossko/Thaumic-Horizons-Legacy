package horizonslegacy.compat.jei;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import thaumiclegacy.api.ThaumicLegacyApi;

/**
 * Hides a page until the research that teaches it is complete, as Thaumic Legacy hides the pages of its own kinds of recipes.
 * In creative every page is there but those whose research is switched off.
 */
final class Learned {
    private static final int LOOK_EVERY = 10;

    /** A kind of page and the research each of its pages needs ("" for none). */
    record Kind<T>(RecipeType<T> type, Function<T, String> research) {
    }

    private final IJeiRuntime runtime;
    private final List<Kind<?>> kinds;
    private Map<String, Boolean> shown = Map.of();

    @Nullable
    private static Learned current;
    private static boolean listening;

    private Learned(IJeiRuntime runtime, List<Kind<?>> kinds) {
        this.runtime = runtime;
        this.kinds = kinds;
    }

    static void watch(IJeiRuntime runtime, List<Kind<?>> kinds) {
        current = new Learned(runtime, kinds);
        if (!listening) {
            listening = true;
            MinecraftForge.EVENT_BUS.addListener(Learned::tick);
        }
    }

    static void stop() {
        current = null;
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.phase == TickEvent.Phase.END && current != null && player != null && player.tickCount % LOOK_EVERY == 0) {
            current.look(player);
        }
    }

    private void look(LocalPlayer player) {
        Map<String, Boolean> now = new HashMap<>();
        if (shown.isEmpty()) {
            kinds.forEach(kind -> researches(kind).forEach(research -> now.put(research, open(player, research))));
        } else {
            shown.keySet().forEach(research -> now.put(research, open(player, research)));
        }
        if (now.equals(shown)) {
            return;
        }
        shown = now;
        kinds.forEach(this::apply);
    }

    private static boolean open(LocalPlayer player, String research) {
        var knowledge = ThaumicLegacyApi.knowledge();
        return research.isEmpty() || !knowledge.isDisabled(research) && (player.isCreative() || knowledge.isComplete(player, research));
    }

    private <T> List<T> pages(Kind<T> kind) {
        return runtime.getRecipeManager().createRecipeLookup(kind.type()).includeHidden().get().toList();
    }

    private <T> List<String> researches(Kind<T> kind) {
        return pages(kind).stream().map(kind.research()).distinct().toList();
    }

    private <T> void apply(Kind<T> kind) {
        List<T> show = new ArrayList<>();
        List<T> hide = new ArrayList<>();
        for (T page : pages(kind)) {
            (shown.getOrDefault(kind.research().apply(page), false) ? show : hide).add(page);
        }
        IRecipeManager recipes = runtime.getRecipeManager();
        if (!show.isEmpty()) {
            recipes.unhideRecipes(kind.type(), show);
        }
        if (!hide.isEmpty()) {
            recipes.hideRecipes(kind.type(), hide);
        }
    }
}
