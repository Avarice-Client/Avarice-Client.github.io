package com.avarice.keybind;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class AvariceKeybinds {

    public static final KeyBinding.Category AVARICE_CATEGORY =
            KeyBinding.Category.create(Identifier.of("avarice", "client"));

    public static KeyBinding OPEN_CONFIG_KEY;
    public static KeyBinding TOGGLE_MACRO_KEY;
    public static KeyBinding FREELOOK_KEY;

    public static void register() {
        OPEN_CONFIG_KEY = KeyBindingHelper.registerKeyBinding(
                new KeyBinding(
                        "key.avarice.open_config",
                        InputUtil.Type.KEYSYM,
                        GLFW.GLFW_KEY_RIGHT_SHIFT,
                        AVARICE_CATEGORY
                )
        );

        TOGGLE_MACRO_KEY = KeyBindingHelper.registerKeyBinding(
                new KeyBinding(
                        "key.avarice.toggle_macro",
                        InputUtil.Type.KEYSYM,
                        GLFW.GLFW_KEY_G,
                        AVARICE_CATEGORY
                )
        );

        FREELOOK_KEY = KeyBindingHelper.registerKeyBinding(
                new KeyBinding(
                        "key.avarice.freelook",
                        InputUtil.Type.KEYSYM,
                        GLFW.GLFW_KEY_L,
                        AVARICE_CATEGORY
                )
        );
    }
}
