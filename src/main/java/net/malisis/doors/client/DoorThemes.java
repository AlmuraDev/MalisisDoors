package net.malisis.doors.client;

import org.inspirenxe.strata.api.control.attribute.popup.Closable;
import org.inspirenxe.strata.api.control.window.Window;
import org.inspirenxe.strata.api.theme.ThemeId;
import org.inspirenxe.strata.api.theme.ThemeRef;

import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;

/**
 * The theme of the mod's screens: Almura's in-game windows' when Almura is installed, so the door factory and digicode look like the
 * rest of the modpack, otherwise Strata's vanilla one.
 */
public final class DoorThemes {
    private static final ThemeRef ALMURA = ThemeRef.of(ThemeId.of("almura", "in_game"));

    private DoorThemes() {}

    public static ThemeRef screens() {
        return ModList.get().isLoaded("almura") ? ALMURA : ThemeRef.platform();
    }

    /**
     * Makes a screen's window's close button (its x) close the screen, as Almura's InGameScreens.closesScreen does: by itself it would
     * close only the window, leaving an empty screen.
     */
    public static Window closesScreen(Window window) {
        window.onEvent(Closable.CLOSE, event -> {
            // Only the window's own: a drop-down inside it closing asks to close too, and that request reaches the window
            if (event.target() != window) {
                return;
            }
            event.cancel();
            Minecraft.getInstance().gui.screen().onClose();
        });
        return window;
    }
}
