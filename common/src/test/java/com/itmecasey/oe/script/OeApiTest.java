package com.itmecasey.oe.script;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.modjs.script.ExtraBindings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;

class OeApiTest {
    @AfterEach
    void forget() {
        OeApi.forget("SERVER");
        OeApi.forget("STARTUP");
    }

    @Test
    void aScriptListensAndAddsAndAReloadForgetsBoth() {
        ExtraBindings.ALL.clear();
        assertTrue(ModJsBridge.install());
        try (Context cx = Context.enter()) {
            Scriptable scope = cx.initStandardObjects();
            ExtraBindings.ALL.getFirst().install("SERVER", cx, scope);
            cx.evaluateString(scope, "var got = [];"
                + "OperatorsExchange.on('sell', function (e) { got.push(e.item() + ' ' + e.count() + ' ' + e.money()) });"
                + "OperatorsExchange.on('buy', function (e) { throw 'broken' });"
                + "OperatorsExchange.addGood('oe:peddler', 'melon', 'minecraft:melon', 4, 20, 1, 2);"
                + "OperatorsExchange.addSwap('oe:peddler', 'melons', {'oe:matches': 2}, 'minecraft:melon', 1, 1, 1);"
                + "OperatorsExchange.setValue('minecraft:melon', 'household', 3, 'common');"
                + "OperatorsExchange.remove('oe:peddler', 'bread')", "test", 1, null);
            ScriptEvents.fire("sell", "someone", "oe:peddler", "oe:mug", 2, 12);
            ScriptEvents.fire("buy", "someone", "oe:peddler", "minecraft:bread", 1, 40);
            assertEquals("oe:mug 2 12", cx.evaluateString(scope, "got.join()", "test", 1, null).toString());
            assertEquals(3, OeApi.owned("SERVER").size());
            assertEquals(List.of(new OeApi.Removed("SERVER", "oe:peddler", "bread")), OeApi.removed());
            assertTrue(OeApi.files().stream().anyMatch(file -> file.json().contains("\"price\":20")));
            assertTrue(OeApi.files().stream().anyMatch(file -> file.json().contains("\"oe:matches\":2")));
            ExtraBindings.ALL.getFirst().install("SERVER", cx, cx.initStandardObjects());
            ScriptEvents.fire("sell", "someone", "oe:peddler", "oe:mug", 1, 6);
            assertEquals("oe:mug 2 12", cx.evaluateString(scope, "got.join()", "test", 1, null).toString());
            assertTrue(OeApi.files().isEmpty() && OeApi.removed().isEmpty());
        }
    }

    @Test
    void clientScriptsGetNothingAndMistakesAreNamed() {
        ExtraBindings.ALL.clear();
        assertTrue(ModJsBridge.install());
        try (Context cx = Context.enter()) {
            Scriptable scope = cx.initStandardObjects();
            ExtraBindings.ALL.getFirst().install("CLIENT", cx, scope);
            assertFalse(scope.has("OperatorsExchange", scope));
        }
        OeApi api = new OeApi("SERVER");
        assertThrows(IllegalArgumentException.class, () -> api.on("nothing", event -> {
        }));
        assertThrows(IllegalArgumentException.class, () -> api.data("nothing", "a:b", "{}"));
        assertEquals(List.of(), api.traders());
        assertEquals(0, api.money("someone"));
    }

    @Test
    void readsAskTheGameAndChangesTellIt() {
        List<String> told = new ArrayList<>();
        OeApi.attach(new OeApi.Game() {
            @Override
            public List<String> traders() {
                return List.of("oe:peddler");
            }

            @Override
            public List<Map<String, Object>> goods(String trader) {
                return List.of();
            }

            @Override
            public List<Map<String, Object>> swaps(String trader) {
                return List.of();
            }

            @Override
            public Map<String, Object> value(String item) {
                return Map.of("value", 6.0);
            }

            @Override
            public Map<String, Object> account(String player, String trader) {
                return null;
            }

            @Override
            public long money(String player) {
                return 40;
            }

            @Override
            public boolean radioWorks() {
                return false;
            }

            @Override
            public void changed() {
                told.add("changed");
            }
        });
        OeApi api = new OeApi("SERVER");
        assertEquals(List.of("oe:peddler"), api.traders());
        assertEquals(40, api.money("someone"));
        assertFalse(api.radioWorks());
        api.remove("oe:peddler", "bread");
        OeApi.forget("SERVER");
        assertEquals(2, told.size());
        OeApi.attach(null);
    }

    @Test
    void kubeJsGetsAScriptOnceAndNothingWithoutIt(@TempDir Path game) throws IOException {
        assertFalse(KubeJsBridge.install(game));
        assertTrue(KubeJsBridge.writeHelper(game));
        Path script = game.resolve("kubejs/startup_scripts/oe.js");
        assertTrue(Files.readString(script).contains("com.itmecasey.oe.script.KubeJsBridge"));
        Files.writeString(script, "// mine");
        assertTrue(KubeJsBridge.writeHelper(game));
        assertEquals("// mine", Files.readString(script));
    }
}
