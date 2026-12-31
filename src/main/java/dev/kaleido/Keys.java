package dev.kaleido;

import com.mojang.blaze3d.platform.InputConstants;
//? if <26.1 {
/*import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
*///?} else {
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
//?}
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/** Key bindings. Both keys are rebindable in Options > Controls under the Kaleido category. */
public final class Keys {
    private Keys() {}

    public static KeyMapping MENU;
    public static KeyMapping ZOOM;

    public static void register() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("kaleido", "main"));
        //? if <26.3 {
        /*MENU = register(new KeyMapping("key.kaleido.menu", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, category));
        ZOOM = register(new KeyMapping("key.kaleido.zoom", InputConstants.Type.KEYSYM, InputConstants.KEY_C, category));
        *///?} else {
        MENU = register(new KeyMapping("key.kaleido.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, category));
        ZOOM = register(new KeyMapping("key.kaleido.zoom", InputConstants.Type.KEYBOARD, InputConstants.KEY_C, category));
        //?}
    }

    private static KeyMapping register(KeyMapping mapping) {
        //? if <26.1 {
        /*return KeyBindingHelper.registerKeyBinding(mapping);
        *///?} else {
        return KeyMappingHelper.registerKeyMapping(mapping);
        //?}
    }
}
