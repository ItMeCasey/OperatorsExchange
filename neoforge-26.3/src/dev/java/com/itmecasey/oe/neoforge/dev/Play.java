package com.itmecasey.oe.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.find.Searches;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Development-only: opens the world scripts/play.py starts, and builds it the first time. */
public final class Play {
    private static final String WORLD = "Trading Post";
    private static boolean opened;
    private static boolean built;
    private static int idle;

    private Play() {
    }

    public static void install() {
        BarelyCoreClient.tick(Play::tick);
    }

    private static void tick(Minecraft minecraft) {
        if (!opened) {
            if (minecraft.gui.overlay() != null || minecraft.level != null || !(minecraft.gui.screen() instanceof TitleScreen) || ++idle < 20) {
                return;
            }
            opened = true;
            idle = 0;
            if (minecraft.getLevelSource().levelExists(WORLD)) {
                built = true;
                minecraft.createWorldOpenFlows().openWorld(WORLD, () -> minecraft.setScreenAndShow(new TitleScreen()));
                return;
            }
            LevelSettings settings = new LevelSettings(WORLD, GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
            minecraft.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
        } else if (!built && minecraft.level != null && minecraft.player != null && ++idle > 60) {
            built = true;
            idle = 0;
            MinecraftServer server = minecraft.getSingleplayerServer();
            server.execute(() -> build(server.getPlayerList().getPlayers().getFirst()));
        } else if (built && "shot".equals(System.getenv("OE_PLAY")) && minecraft.player != null && ++idle % 60 == 0) {
            if (idle > 180) {
                System.out.println("OE-PLAY checked");
                minecraft.stop();
                return;
            }
            Screenshot.grab(minecraft.gameDirectory, "play_" + idle + ".png", minecraft.gameRenderer.mainRenderTarget(), 1, message -> {
            });
            minecraft.player.setYRot(idle == 60 ? 180 : 0);
        }
    }

    private static void run(ServerPlayer player, String command) {
        MinecraftServer server = player.level().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput().withEntity(player), command);
    }

    private static void place(ServerPlayer player, String item, BlockPos ground) {
        ItemStack stack = new ItemStack(OeContent.ITEMS.get(item));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ((BlockItem) stack.getItem()).useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground).add(0, .5, 0), Direction.UP, ground, false)));
    }

    private static void build(ServerPlayer player) {
        ServerLevel level = player.level();
        int g = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
        for (String rule : new String[] {"spawn_mobs", "advance_time", "advance_weather"}) {
            run(player, "gamerule minecraft:" + rule + " false");
        }
        run(player, "time set noon");
        run(player, "weather clear");
        run(player, "kill @e[type=slime]");
        run(player, "fill -10 " + (g - 1) + " -10 10 " + (g - 1) + " 10 minecraft:smooth_stone");
        run(player, "fill -10 " + g + " 9 10 " + (g + 4) + " 9 minecraft:light_gray_concrete");
        // trading, straight ahead
        run(player, "tp @s 0.5 " + g + " 0.5 0 0");
        place(player, "radio", new BlockPos(0, g - 1, 5));
        place(player, "shelf", new BlockPos(3, g - 1, 8));
        // everything that can be searched, behind the player
        List<String> kinds = List.copyOf(OeContent.FINDS.keySet());
        for (int i = 0; i < kinds.size(); i++) {
            int x = -7 + i % 8 * 2;
            int z = -5 - i / 8 * 2;
            if (kinds.get(i).equals("jacket")) {
                run(player, "setblock " + x + " " + g + " " + (z - 1) + " minecraft:light_gray_concrete");
                run(player, "setblock " + x + " " + (g + 1) + " " + (z - 1) + " minecraft:light_gray_concrete");
                Searches.putContainer(level, kinds.get(i), "house", new BlockPos(x, g + 1, z), Direction.SOUTH, false);
            } else {
                Searches.putContainer(level, kinds.get(i), "house", new BlockPos(x, g, z), Direction.SOUTH, false);
            }
        }
        // loose things to pick up, to the left
        int i = 0;
        for (String name : Catalog.RESTS.keySet()) {
            Searches.put(level, new ItemStack(OeContent.ITEMS.get(name)), new Vec3(4.5 + i % 6 * .6, g, -1.5 + i / 6 * .6));
            i++;
        }
        player.getInventory().clearContent();
        List<String> loot = List.of("mug", "cigarettes", "teddy_bear", "flip_phone", "golden_duck", "matches", "batteries");
        for (int n = 0; n < loot.size(); n++) {
            player.getInventory().setItem(9 + n, new ItemStack(OeContent.ITEMS.get(loot.get(n)), loot.get(n).equals("golden_duck") ? 1 : 4));
        }
        player.getInventory().setItem(8, new ItemStack(OeContent.ITEMS.get("bundle"), 5));
        if (BarelyCoreMods.isLoaded("oa")) {
            run(player, "loot give @s loot oe:kit/armory/quartermaster");
        }
        run(player, "setworldspawn 0 " + g + " 0");
        run(player, "spawnpoint @a 0 " + g + " 0");
        System.out.println("OE-PLAY ready");
    }
}
