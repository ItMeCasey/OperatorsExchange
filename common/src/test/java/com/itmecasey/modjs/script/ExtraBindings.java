package com.itmecasey.modjs.script;

import java.util.ArrayList;
import java.util.List;

/** Stands in for ModJS in the tests. */
public final class ExtraBindings {
    public static final List<BindingProvider> ALL = new ArrayList<>();

    private ExtraBindings() {
    }

    public static void register(BindingProvider provider) {
        ALL.add(provider);
    }
}
