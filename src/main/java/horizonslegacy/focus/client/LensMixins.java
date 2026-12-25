package horizonslegacy.focus.client;

import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Adds the mixin into Embeddium's chunk reader only where Embeddium, or Rubidium with the same classes, is there. */
public final class LensMixins implements IMixinConfigPlugin {
    private static final List<String> READERS = List.of("embeddium", "rubidium");

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> mine, Set<String> others) {
    }

    @Override
    public List<String> getMixins() {
        return READERS.stream().anyMatch(id -> LoadingModList.get().getModFileById(id) != null) ? List.of("EmbeddiumSliceMixin") : List.of();
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }
}
