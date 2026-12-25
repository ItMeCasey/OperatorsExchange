package com.itmecasey.oe.compat.jade;

import com.itmecasey.oe.Ids;
import com.itmecasey.oe.block.CrateBlock;
import com.itmecasey.oe.block.RadioBlock;
import com.itmecasey.oe.block.ShelfBlock;
import com.itmecasey.oe.compat.LookAt;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade finds this by its annotation, so nothing here loads without it. */
@WailaPlugin
public class ExchangeJadePlugin implements IWailaPlugin {
    private static final String KEY = "oe_lines";

    private enum Text implements IComponentProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            accessor.getServerData().read(KEY, ComponentSerialization.CODEC.listOf(), accessor.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE))
                .ifPresent(lines -> lines.forEach(tooltip::add));
        }

        @Override
        public Identifier getUid() {
            return Ids.id("block");
        }
    }

    private enum Data implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getLevel() instanceof ServerLevel level) {
                List<Component> lines = LookAt.of(level, accessor.getPosition(), accessor.getBlockEntity());
                data.store(KEY, ComponentSerialization.CODEC.listOf(), level.registryAccess().createSerializationContext(NbtOps.INSTANCE), lines);
            }
        }

        @Override
        public Identifier getUid() {
            return Ids.id("block");
        }
    }

    @Override
    public void register(IWailaCommonRegistration registration) {
        for (Class<?> block : List.of(CrateBlock.class, ShelfBlock.class, RadioBlock.class)) {
            registration.registerBlockDataProvider(Data.INSTANCE, block);
        }
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Text.INSTANCE, CrateBlock.class);
        registration.registerBlockComponent(Text.INSTANCE, ShelfBlock.class);
        registration.registerBlockComponent(Text.INSTANCE, RadioBlock.class);
    }
}
