package com.itmecasey.oe.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.Ids;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.block.CrateBlock;
import com.itmecasey.oe.block.CrateBlockEntity;
import com.itmecasey.oe.compat.Kind;
import com.itmecasey.oe.deal.Orders;
import net.minecraft.core.GlobalPos;
import com.itmecasey.oe.block.RadioBlock;
import com.itmecasey.oe.deal.Ledgers;
import com.itmecasey.oe.deal.Trading;
import com.itmecasey.oe.find.FindBlock;
import com.itmecasey.oe.find.FindBlockEntity;
import com.itmecasey.oe.find.Searches;
import com.itmecasey.oe.find.SetupMenu;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Development-only. Shows the blocks, the items and the trading screen in a real client, saves frames to run/screenshots and quits. */
public final class Tour {
    private static final String WORLD = "oe_shots";

    private record Step(int delay, Runnable action) {
    }

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean loading;
    private static boolean planned;
    private static int idle;
    private static int wait;
    private static int g;

    private Tour() {
    }

    public static void install() {
        BarelyCoreClient.tick(Tour::tick);
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.mouseHandler.isMouseGrabbed()) {
            minecraft.mouseHandler.releaseMouse();
        }
        if (!loading) {
            createWorld(minecraft);
        } else if (!planned) {
            if (minecraft.level != null && minecraft.player != null && minecraft.gui.screen() == null && ++idle > 60) {
                planned = true;
                g = minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                plan();
                wait = 5;
            }
        } else if (wait > 0) {
            wait--;
        } else {
            Step step = STEPS.poll();
            if (step != null) {
                step.action().run();
                wait = STEPS.isEmpty() ? 0 : STEPS.peek().delay();
            }
        }
    }

    private static void createWorld(Minecraft minecraft) {
        if (minecraft.gui.overlay() != null || minecraft.level != null || minecraft.gui.screen() == null || ++idle < 20) {
            return;
        }
        minecraft.options.pauseOnLostFocus = false;
        minecraft.options.chatVisibility().set(ChatVisiblity.HIDDEN);
        LevelStorageSource source = minecraft.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                System.out.println("OE-TOUR could not delete the old world: " + e);
            }
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        loading = true;
        idle = 0;
        minecraft.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
            registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
    }

    private static void then(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    private static void shot(int delay, String name) {
        then(delay, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.gui.toastManager().clear();
            Screenshot.grab(minecraft.gameDirectory, "oe_" + name + ".png", minecraft.gameRenderer.mainRenderTarget(), 1, message -> {
            });
            System.out.println("OE-TOUR shot " + name + " gui scale " + minecraft.getWindow().getGuiScale() + " window " + minecraft.getWindow().getWidth() + "x" + minecraft.getWindow().getHeight());
        });
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void command(String text) {
        onServer(player -> {
            MinecraftServer server = player.level().getServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput().withEntity(player), text);
        });
    }

    private static void scale(int scale) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.options.guiScale().set(scale);
        minecraft.resizeGui();
    }

    /** Where the pointer would be, through the screen's own handlers. The real one is never touched. */
    private static void click(int x, int y, int button) {
        Screen screen = Minecraft.getInstance().gui.screen();
        int left = (screen.width - 450) / 2;
        int top = (screen.height - 238) / 2;
        MouseButtonEvent event = new MouseButtonEvent(left + x, top + y, new MouseButtonInfo(button == 0 ? InputConstants.MOUSE_BUTTON_LEFT : InputConstants.MOUSE_BUTTON_RIGHT, 0));
        screen.mouseClicked(event, false);
        screen.mouseReleased(event);
    }

    private static void place(ServerPlayer player, String item, BlockPos ground) {
        ItemStack stack = new ItemStack(OeContent.ITEMS.get(item));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ((BlockItem) stack.getItem()).useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground).add(0, .5, 0), Direction.UP, ground, false)));
    }

    /** What can be searched and what lies around. With OE_TOUR=finds only this. */
    private static void finds() {
        then(1, () -> {
            command("time set noon");
            command("fill -8 " + (g - 1) + " 20 8 " + (g - 1) + " 36 minecraft:smooth_stone");
            command("fill -8 " + g + " 32 8 " + (g + 5) + " 32 minecraft:light_gray_concrete");
            command("tp @s 0.5 " + (g + 1) + " 25.5 0 22");
        });
        List<String> kinds = List.copyOf(OeContent.FINDS.keySet());
        then(10, () -> onServer(player -> {
            player.getInventory().clearContent();
            for (int i = 0; i < kinds.size(); i++) {
                Searches.putContainer(player.level(), kinds.get(i), "house", findAt(kinds, i), Direction.NORTH, false);
            }
        }));
        shot(20, "finds_shut");
        then(2, () -> onServer(player -> {
            for (int i = 0; i < kinds.size(); i++) {
                player.level().setBlockAndUpdate(findAt(kinds, i), player.level().getBlockState(findAt(kinds, i)).setValue(FindBlock.OPEN, true));
            }
        }));
        shot(20, "finds_open");
        for (int i = 0; i < kinds.size(); i += 4) {
            BlockPos at = findAt(kinds, i);
            then(2, () -> command("tp @s " + (at.getX() - 1.2) + " " + (g + .2) + " " + (at.getZ() - 2.2) + " -25 22"));
            shot(10, "finds_near" + i / 4);
        }
        then(2, () -> onServer(player -> {
            BlockPos at = new BlockPos(0, g, 24);
            command("tp @s 0.5 " + g + " 22 0 20");
            Searches.putContainer(player.level(), "supply_crate", "bunker", at, Direction.NORTH, false);
        }));
        then(10, () -> onServer(player -> player.level().getBlockState(new BlockPos(0, g, 24)).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(new BlockPos(0, g, 24)), Direction.UP, new BlockPos(0, g, 24), false))));
        shot(8, "search_start");
        shot(45, "search_middle");
        shot(200, "search_end");
        then(2, () -> scale(2));
        shot(5, "search_small");
        then(2, () -> {
            scale(4);
            Minecraft.getInstance().player.closeContainer();
        });
        then(5, () -> onServer(player -> {
            BlockPos at = new BlockPos(2, g, 24);
            Searches.putContainer(player.level(), "jacket", "", at, Direction.NORTH, false);
            FindBlockEntity box = (FindBlockEntity) player.level().getBlockEntity(at);
            int tries = 0;
            do {
                player.closeContainer();
                box.set("", 0);
                player.level().getBlockState(at).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            } while (box.cache().total() > 0 && ++tries < 200);
        }));
        shot(10, "search_empty");
        then(2, () -> Minecraft.getInstance().player.closeContainer());
        then(2, () -> command("gamemode creative"));
        then(5, () -> onServer(player -> Searches.SETUP.open(player, OeContent.FINDS.get("supply_crate").getName(), new SetupMenu.Now("bunker", 30),
            (id, inventory, who) -> SetupMenu.of(id, (FindBlockEntity) player.level().getBlockEntity(new BlockPos(0, g, 24))))));
        shot(10, "setup");
        then(2, () -> {
            Screen screen = Minecraft.getInstance().gui.screen();
            MouseButtonEvent event = new MouseButtonEvent(screen.width / 2 + 40, screen.height / 2 - 6, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
            screen.mouseClicked(event, false);
            screen.mouseReleased(event);
        });
        shot(10, "setup_places");
        then(2, () -> Minecraft.getInstance().player.closeContainer());
        then(2, () -> onServer(player -> {
            int i = 0;
            for (String name : Catalog.RESTS.keySet()) {
                Searches.put(player.level(), new ItemStack(OeContent.ITEMS.get(name)), new Vec3(-2.75 + i % 12 * .5, g, 26 + i / 12 * .5));
                i++;
            }
            command("gamemode spectator");
            command("fill -4 " + g + " 24 4 " + g + " 24 air");
            command("tp @s 0 " + (g + .6) + " 24.2 0 45");
        }));
        shot(20, "loose_far");
        then(2, () -> command("tp @s -1.2 " + (g - .7) + " 25.1 0 45"));
        shot(10, "loose_near");
        then(2, () -> onServer(player -> {
            Searches.put(player.level(), new ItemStack(net.minecraft.world.item.Items.IRON_SWORD), new Vec3(-1.5, g, 25.6));
            Searches.put(player.level(), new ItemStack(OeContent.ITEMS.get("radio")), new Vec3(-.7, g, 25.6));
        }));
        shot(10, "loose_other");
        then(2, () -> onServer(player -> {
            player.level().setBlockAndUpdate(new BlockPos(-3, g, 25), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            Searches.putContainer(player.level(), "locker", "house", new BlockPos(-3, g, 25), Direction.NORTH, true);
            player.level().setBlockAndUpdate(new BlockPos(-3, g, 23), OeContent.RADIO.defaultBlockState());
        }));
        then(10, Tour::weaponUse);
    }

    /** With Operator's Armory: what the use button does with a weapon in the hand. */
    private static void weaponUse() {
        if (!com.itmecasey.barelycore.api.compat.BarelyCoreMods.isLoaded("oa")) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        var real = minecraft.hitResult;
        try {
            var canUse = Class.forName("com.itmecasey.oa.client.GunHands").getDeclaredMethod("canUse", Minecraft.class);
            canUse.setAccessible(true);
            var loot = minecraft.level.getEntitiesOfClass(com.itmecasey.oe.find.FindEntity.class, minecraft.player.getBoundingBox().inflate(4)).getFirst();
            BlockPos locker = new BlockPos(-3, g, 25);
            minecraft.hitResult = new net.minecraft.world.phys.EntityHitResult(loot);
            boolean takes = (boolean) canUse.invoke(null, minecraft);
            minecraft.hitResult = new BlockHitResult(Vec3.atCenterOf(locker), Direction.NORTH, locker, false);
            boolean searches = (boolean) canUse.invoke(null, minecraft);
            BlockPos radio = new BlockPos(-3, g, 23);
            minecraft.hitResult = new BlockHitResult(Vec3.atCenterOf(radio), Direction.NORTH, radio, false);
            boolean calls = (boolean) canUse.invoke(null, minecraft);
            minecraft.hitResult = new BlockHitResult(Vec3.atCenterOf(locker.below()), Direction.UP, locker.below(), false);
            boolean floor = (boolean) canUse.invoke(null, minecraft);
            System.out.println("OE-TOUR " + (takes && searches && calls && !floor ? "good" : "FAILED") + ": with a weapon loot " + takes + ", furniture " + searches + ", radio " + calls + ", floor " + floor);
        } catch (ReflectiveOperationException e) {
            System.out.println("OE-TOUR FAILED: " + e);
        } finally {
            minecraft.hitResult = real;
        }
    }

    private static BlockPos findAt(List<String> kinds, int i) {
        // the jacket hangs on the wall, one block above the floor
        return kinds.get(i).equals("jacket") ? new BlockPos(0, g + 1, 31) : new BlockPos(-5 + i % 6 * 2, g, i / 6 * 2 + 28);
    }

    /** What Jade or SMWTI say about the blocks, and the pages of whichever recipe viewer is there. */
    private static void viewers() {
        BlockPos radio = new BlockPos(0, g, 3);
        BlockPos crate = new BlockPos(-3, g, 3);
        then(1, () -> {
            command("time set noon");
            command("weather clear");
            command("fill -8 " + (g - 1) + " -8 8 " + (g - 1) + " 8 minecraft:smooth_stone");
            command("tp @s 0.5 " + g + " 0.5 0 0");
        });
        then(10, () -> onServer(player -> {
            place(player, "radio", new BlockPos(0, g - 1, 3));
            place(player, "shelf", new BlockPos(3, g - 1, 3));
            player.level().setBlockAndUpdate(crate, OeContent.CRATE.defaultBlockState());
            ((CrateBlockEntity) player.level().getBlockEntity(crate)).own(player.getUUID(), player.getGameProfile().name(), GlobalPos.of(player.level().dimension(), radio));
            ((CrateBlockEntity) player.level().getBlockEntity(crate)).put(new ItemStack(net.minecraft.world.item.Items.BREAD, 3));
            Orders.of(player.level().getServer()).add(player.getUUID(), player.getGameProfile().name(), GlobalPos.of(player.level().dimension(), radio),
                player.level().getServer().overworld().getGameTime() + 6000, List.of(new ItemStack(net.minecraft.world.item.Items.APPLE)));
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }));
        then(10, () -> command("tp @s 0.5 " + g + " 1.2 0 35"));
        shot(30, "look_radio");
        then(2, () -> command("tp @s -2.5 " + g + " 1.2 0 40"));
        shot(30, "look_crate");
        then(2, () -> command("tp @s 3.5 " + g + " 1.2 0 20"));
        shot(30, "look_shelf");
        for (Kind kind : Kind.values()) {
            then(5, () -> {
                scale(3);
                Minecraft.getInstance().gui.setScreen(new InventoryScreen(Minecraft.getInstance().player));
            });
            then(10, () -> Viewers.open(kind));
            shot(20, "page_" + kind.name().toLowerCase(java.util.Locale.ROOT));
            then(2, () -> Minecraft.getInstance().gui.setScreen(null));
        }
    }

    private static void end() {
        then(5, () -> {
            System.out.println("OE-TOUR done");
            Minecraft.getInstance().stop();
        });
    }

    private static void plan() {
        if ("viewers".equals(System.getenv("OE_TOUR"))) {
            viewers();
            end();
            return;
        }
        if ("finds".equals(System.getenv("OE_TOUR"))) {
            finds();
            end();
            return;
        }
        then(1, () -> {
            command("time set noon");
            command("weather clear");
            command("fill -8 " + (g - 1) + " -8 8 " + (g - 1) + " 8 minecraft:smooth_stone");
            command("fill -8 " + g + " 4 8 " + (g + 5) + " 4 minecraft:light_gray_concrete");
            command("recipe give @s *");
            command("tp @s 0.5 " + g + " 0.5 0 0");
        });
        then(10, () -> onServer(player -> {
            place(player, "radio", new BlockPos(0, g - 1, 3));
            place(player, "shelf", new BlockPos(3, g - 1, 3));
            player.level().setBlockAndUpdate(new BlockPos(-3, g, 3), OeContent.RADIO.defaultBlockState().setValue(RadioBlock.LIT, false));
            player.level().setBlockAndUpdate(new BlockPos(-4, g, 3), OeContent.CRATE.defaultBlockState());
            player.level().setBlockAndUpdate(new BlockPos(-5, g, 3), OeContent.CRATE.defaultBlockState().setValue(CrateBlock.LID, CrateBlock.Lid.OPEN));
            player.level().setBlockAndUpdate(new BlockPos(-6, g, 3), OeContent.CRATE.defaultBlockState().setValue(CrateBlock.LID, CrateBlock.Lid.EMPTY));
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }));
        shot(20, "blocks");
        then(2, () -> command("tp @s 2.5 " + g + " 1.6 0 5"));
        shot(10, "shelf_empty");
        then(2, () -> onServer(player -> {
            BlockPos shelf = new BlockPos(3, g, 3);
            Catalog.SHELF.keySet().forEach(piece -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OeContent.ITEMS.get(piece)));
                player.level().getBlockState(shelf).useItemOn(player.getMainHandItem(), player.level(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(shelf), Direction.NORTH, shelf, false));
            });
        }));
        shot(15, "shelf_full");
        then(2, () -> command("tp @s 5.5 " + g + " 1.2 35 15"));
        shot(10, "shelf_side");
        then(2, () -> command("tp @s -4.5 " + (g + 1) + " 0.8 0 35"));
        shot(10, "crates");
        List<String> all = new ArrayList<>(OeContent.ITEMS.keySet());
        for (int page = 0; page * 27 < all.size(); page++) {
            int from = page * 27;
            then(2, () -> onServer(player -> {
                player.getInventory().clearContent();
                for (int i = 0; i < 27 && from + i < all.size(); i++) {
                    player.getInventory().setItem(9 + i, new ItemStack(OeContent.ITEMS.get(all.get(from + i))));
                }
            }));
            then(5, () -> {
                scale(4);
                Minecraft.getInstance().gui.setScreen(new InventoryScreen(Minecraft.getInstance().player));
            });
            shot(10, "items" + page);
            then(2, () -> Minecraft.getInstance().gui.setScreen(null));
        }
        for (String hand : List.of("golden_duck", "radio", "notes")) {
            then(2, () -> onServer(player -> {
                player.getInventory().clearContent();
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OeContent.ITEMS.get(hand)));
            }));
            shot(15, "hand_" + hand);
        }
        then(2, () -> onServer(player -> {
            player.getInventory().clearContent();
            List<String> loot = List.of("mug", "cigarettes", "teddy_bear", "flip_phone", "golden_duck", "matches", "batteries");
            for (int i = 0; i < loot.size(); i++) {
                player.getInventory().setItem(9 + i, new ItemStack(OeContent.ITEMS.get(loot.get(i)), i == 4 ? 1 : 4));
            }
            player.getInventory().setItem(0, new ItemStack(OeContent.ITEMS.get("bundle"), 3));
            player.getInventory().setItem(1, new ItemStack(OeContent.ITEMS.get("note"), 7));
            command("tp @s 0.5 " + g + " 1.5 0 20");
        }));
        then(10, () -> onServer(player -> Trading.open(player, new BlockPos(0, g, 3))));
        shot(15, "trade_peddler");
        then(2, () -> {
            click(292, 45, 0);
            click(292, 45, 0);
            click(326, 45, 0);
            click(140, 50, 0);
        });
        shot(5, "trade_picked");
        then(2, () -> click(386, 202, 0));
        shot(10, "trade_dealt");
        then(2, () -> onServer(player -> {
            Ledgers ledgers = Ledgers.of(player.level().getServer());
            ledgers.account(player.getUUID(), Ids.id("quartermaster")).earn(6000);
            ledgers.account(player.getUUID(), Ids.id("pawnbroker")).earn(21000);
            Trading.open(player, new BlockPos(0, g, 3));
        }));
        String[] names = {"technician", "pawnbroker", "quartermaster", "collector"};
        for (int i = 0; i < names.length; i++) {
            int row = i + 1;
            then(8, () -> click(60, 40 + row * 38, 0));
            shot(6, "trade_" + names[i]);
        }
        then(2, () -> {
            OeConfig.deliveryMinutes = () -> 0;
            scale(2);
        });
        shot(5, "trade_small");
        then(2, () -> click(60, 40 + 3 * 38, 0));
        then(2, () -> {
            Screen screen = Minecraft.getInstance().gui.screen();
            screen.mouseScrolled((screen.width - 450) / 2 + 150, (screen.height - 238) / 2 + 100, 0, -8);
        });
        shot(5, "trade_scrolled");
        then(2, () -> {
            click(140, 60, 0);
        });
        then(3, () -> click(386, 202, 0));
        then(5, () -> {
            scale(4);
            Minecraft.getInstance().gui.setScreen(null);
        });
        shot(60, "delivered");
        then(2, () -> onServer(player -> {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos pos = new BlockPos(0, g, 3).relative(side);
                if (player.level().getBlockState(pos).is(OeContent.CRATE)) {
                    player.level().getBlockState(pos).useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
                }
            }
        }));
        shot(15, "crate_open");
        then(2, () -> Minecraft.getInstance().player.closeContainer());
        finds();
        end();
    }
}
