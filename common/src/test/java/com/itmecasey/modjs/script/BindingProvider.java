package com.itmecasey.modjs.script;

/** Stands in for ModJS in the tests, with the same shape. */
public interface BindingProvider {
    void install(Object type, Object cx, Object scope);
}
