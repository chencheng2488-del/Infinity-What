package com.bandybus.infwhat.compat;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Optional;

/**
 * Optional Curios bridge. No Curios type is referenced by the core classes, so the
 * mod still loads when Curios is absent.
 */
public final class CuriosCompat {
    private static final String API = "top.theillusivec4.curios.api.CuriosApi";
    private static final String ITEM = "top.theillusivec4.curios.api.type.capability.ICurioItem";
    private static final String HANDLER =
            "top.theillusivec4.curios.api.type.capability.ICuriosItemHandler";

    private CuriosCompat() {
    }

    public static void register(Item item) {
        if (!ModList.get().isLoaded("curios")) {
            return;
        }
        try {
            Class<?> api = Class.forName(API);
            Class<?> itemType = Class.forName(ITEM);
            Object curio = Proxy.newProxyInstance(
                    itemType.getClassLoader(),
                    new Class<?>[]{itemType},
                    (proxy, method, args) -> {
                        if (method.getDeclaringClass() == Object.class) {
                            return switch (method.getName()) {
                                case "toString" -> "immortal_totem_curio";
                                case "hashCode" -> System.identityHashCode(proxy);
                                case "equals" -> proxy == args[0];
                                default -> null;
                            };
                        }
                        if (method.isDefault()) {
                            return InvocationHandler.invokeDefault(proxy, method, args);
                        }
                        return null;
                    });
            api.getMethod("registerCurio", Item.class, itemType)
                    .invoke(null, item, curio);
        } catch (Throwable error) {
            InfinityWhat.LOGGER.warn("Infinity What: could not register immortal totem as a Curios item", error);
        }
    }

    public static boolean isEquipped(Player player, Item item) {
        if (!ModList.get().isLoaded("curios")) {
            return false;
        }
        try {
            Object result = Class.forName(API).getMethod("getCuriosInventory", LivingEntity.class)
                    .invoke(null, player);
            Object handler = unwrap(result);
            if (handler == null) {
                return false;
            }
            return Boolean.TRUE.equals(Class.forName(HANDLER)
                    .getMethod("isEquipped", Item.class).invoke(handler, item));
        } catch (Throwable error) {
            InfinityWhat.LOGGER.warn("Infinity What: Curios inventory lookup failed", error);
            return false;
        }
    }

    /**
     * Curios 1.21 returns Optional; older Curios returns Forge's LazyOptional.
     */
    private static Object unwrap(Object result) throws ReflectiveOperationException {
        if (result instanceof Optional<?> optional) {
            return optional.orElse(null);
        }
        Method resolve = result.getClass().getMethod("resolve");
        Object resolved = resolve.invoke(result);
        return resolved instanceof Optional<?> optional ? optional.orElse(null) : null;
    }
}
