package com.itmecasey.oe.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.oe.Catalog;
import com.itmecasey.oe.Ids;
import com.itmecasey.oe.OeConfig;
import com.itmecasey.oe.OeContent;
import com.itmecasey.oe.block.CrateBlock;
import com.itmecasey.oe.block.RadioBlock;
import com.itmecasey.oe.deal.Ledgers;
import com.itmecasey.oe.deal.Trading;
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
        int left = (screen.width - 426) / 2;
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

    private static void plan() {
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
            screen.mouseScrolled((screen.width - 426) / 2 + 150, (screen.height - 238) / 2 + 100, 0, -8);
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
        then(5, () -> {
            System.out.println("OE-TOUR done");
            Minecraft.getInstance().stop();
        });
    }
}
