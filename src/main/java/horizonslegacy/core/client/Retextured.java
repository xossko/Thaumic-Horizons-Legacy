package horizonslegacy.core.client;

import com.mojang.datafixers.util.Pair;
import horizonslegacy.HorizonsLegacy;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.UndeadHorseRenderer;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.vehicle.Boat;

/** Vanilla's renderers with a texture of the mod: textures/entity/&lt;name&gt;.png. */
public final class Retextured {
    private Retextured() {
    }

    public static ResourceLocation texture(String name) {
        return HorizonsLegacy.id("textures/entity/" + name + ".png");
    }

    public static EntityRendererProvider<Cat> cat(ResourceLocation texture) {
        return context -> new CatRenderer(context) {
            @Override
            public ResourceLocation getTextureLocation(Cat cat) {
                return texture;
            }
        };
    }

    public static EntityRendererProvider<Cow> cow(String name) {
        ResourceLocation texture = texture(name);
        return context -> new CowRenderer(context) {
            @Override
            public ResourceLocation getTextureLocation(Cow cow) {
                return texture;
            }
        };
    }

    public static EntityRendererProvider<Chicken> chicken(String name) {
        ResourceLocation texture = texture(name);
        return context -> new ChickenRenderer(context) {
            @Override
            public ResourceLocation getTextureLocation(Chicken chicken) {
                return texture;
            }
        };
    }

    public static EntityRendererProvider<Pig> pig(String name) {
        ResourceLocation texture = texture(name);
        return context -> new PigRenderer(context) {
            @Override
            public ResourceLocation getTextureLocation(Pig pig) {
                return texture;
            }
        };
    }

    public static EntityRendererProvider<Wolf> wolf(String name) {
        ResourceLocation texture = texture(name);
        return context -> new WolfRenderer(context) {
            @Override
            public ResourceLocation getTextureLocation(Wolf wolf) {
                return texture;
            }
        };
    }

    public static EntityRendererProvider<AbstractHorse> horse(ResourceLocation texture) {
        return context -> new UndeadHorseRenderer(context, ModelLayers.ZOMBIE_HORSE) {
            @Override
            public ResourceLocation getTextureLocation(AbstractHorse horse) {
                return texture;
            }
        };
    }

    public static <T extends Spider> EntityRendererProvider<T> spider(String name) {
        ResourceLocation texture = texture(name);
        return context -> new SpiderRenderer<T>(context) {
            @Override
            public ResourceLocation getTextureLocation(T spider) {
                return texture;
            }
        };
    }

    public static EntityRendererProvider<Slime> slime(String name) {
        ResourceLocation texture = texture(name);
        return context -> new SlimeRenderer(context) {
            @Override
            public ResourceLocation getTextureLocation(Slime slime) {
                return texture;
            }
        };
    }

    public static EntityRendererProvider<Boat> boat(String name) {
        ResourceLocation texture = texture(name);
        return context -> {
            ListModel<Boat> model = new BoatModel(context.bakeLayer(ModelLayers.createBoatModelName(Boat.Type.OAK)));
            return new BoatRenderer(context, false) {
                @Override
                public Pair<ResourceLocation, ListModel<Boat>> getModelWithLocation(Boat boat) {
                    return Pair.of(texture, model);
                }
            };
        };
    }
}
