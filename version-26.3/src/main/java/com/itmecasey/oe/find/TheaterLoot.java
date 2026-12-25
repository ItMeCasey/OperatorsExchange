package com.itmecasey.oe.find;

import com.itmecasey.oe.deal.RaidMark;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** Fills the places for loot that Operator's Theater draws for a raid. Asked by reflection, so that neither mod needs the other. */
final class TheaterLoot {
    private static final Logger LOG = LogUtils.getLogger();

    private TheaterLoot() {
    }

    static void init() {
        try {
            Class<?> host = Class.forName("com.itmecasey.ot.raid.RaidLoot");
            Class<?> placer = Class.forName("com.itmecasey.ot.raid.RaidLoot$Placer");
            Reader container = new Reader(Class.forName("com.itmecasey.ot.raid.LootSpots$Container"), "kind", "place", "pos", "facing", "block");
            Reader loose = new Reader(Class.forName("com.itmecasey.ot.raid.LootSpots$Loose"), "place", "pos");
            Object ours = Proxy.newProxyInstance(placer.getClassLoader(), new Class<?>[] {placer}, (proxy, method, args) -> switch (method.getName()) {
                case "place" -> {
                    place((ServerLevel) args[0], container, (List<?>) args[3], loose, (List<?>) args[4]);
                    yield null;
                }
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                default -> "loot of Operator's Exchange";
            });
            host.getMethod("onPlace", placer).invoke(null, ours);
        } catch (ReflectiveOperationException e) {
            LOG.error("This version of Operator's Theater does not say where loot belongs, so raids have none", e);
        }
    }

    private static void place(ServerLevel level, Reader container, List<?> containers, Reader loose, List<?> spots) {
        try {
            for (Object spot : containers) {
                String kind = (String) container.get(spot, 0);
                BlockPos pos = (BlockPos) container.get(spot, 2);
                if (!Searches.putContainer(level, kind, (String) container.get(spot, 1), pos, (Direction) container.get(spot, 3), (boolean) container.get(spot, 4))) {
                    LOG.debug("No room for a {} at {}", kind, pos);
                }
            }
            for (Object spot : spots) {
                Vec3 at = (Vec3) loose.get(spot, 1);
                ItemStack stack = Finds.loose(level, (String) loose.get(spot, 0), at);
                if (!stack.isEmpty()) {
                    RaidMark.on(stack);
                    Searches.put(level, stack, at);
                }
            }
        } catch (ReflectiveOperationException | ClassCastException e) {
            LOG.error("A raid's places for loot cannot be read", e);
        }
    }

    private static final class Reader {
        private final Method[] parts;

        Reader(Class<?> type, String... names) throws NoSuchMethodException {
            parts = new Method[names.length];
            for (int i = 0; i < names.length; i++) {
                parts[i] = type.getMethod(names[i]);
            }
        }

        Object get(Object from, int part) throws ReflectiveOperationException {
            return parts[part].invoke(from);
        }
    }
}
