package com.itmecasey.oe.neoforge.dev;

import com.itmecasey.oe.Ids;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;

/** Development-only: keeps JEI's runtime for the client tour. */
@JeiPlugin
public class ViewerJeiHook implements IModPlugin {
    static IJeiRuntime runtime;

    @Override
    public Identifier getPluginUid() {
        return Ids.id("tour");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime available) {
        runtime = available;
    }
}
