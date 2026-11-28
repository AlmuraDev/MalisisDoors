package net.malisis.doors.client;

import org.inspirenxe.strata.api.ComponentFactory;
import org.inspirenxe.strata.api.component.Component;
import org.inspirenxe.strata.api.control.button.Button;
import org.inspirenxe.strata.api.control.display.Label;
import org.inspirenxe.strata.api.control.window.Window;
import org.inspirenxe.strata.api.layout.Anchor;
import org.inspirenxe.strata.api.layout.Orientation;
import org.inspirenxe.strata.api.layout.StackPanel;
import org.inspirenxe.strata.api.screen.Screen;
import org.inspirenxe.strata.api.text.Text;

import net.malisis.doors.block.MalisisDoorBlock;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.network.MDNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * A door's digicode (1.12.2: DigicodeGui and Digicode): a keypad and a six digit display. V sends the code, which the server checks;
 * a wrong code clears the display.
 */
public final class DigicodeScreen implements Screen {
    private static final int MAX_DIGITS = 6;
    private static final float KEY = 16f;
    private static final int DISPLAY_COLOR = 0xFF00CC00;

    private final BlockPos pos;
    private String entered = "";
    private Label display;

    public DigicodeScreen(BlockPos pos) {
        this.pos = pos;
    }

    @Override
    public Text title() {
        return Text.of(I18n.get("gui.malisisdoors.digicode"));
    }

    @Override
    public Component<?> build(ComponentFactory factory) {
        display = factory.label(displayText());
        StackPanel keys = factory.stackPanel().setSpacing(2f).add(display);
        String[][] rows = { { "1", "2", "3" }, { "4", "5", "6" }, { "7", "8", "9" }, { "C", "0", "V" } };
        for (String[] row : rows) {
            StackPanel line = factory.stackPanel(Orientation.HORIZONTAL).setSpacing(2f);
            for (String key : row) {
                line.add(factory.button(Text.of(key)).setSize(KEY, KEY).onEvent(Button.PRESSED, event -> press(key)));
            }
            keys.add(line);
        }
        Window window = factory.window(title())
            .setMovable(false)
            .setResizable(false)
            .setCollapsible(false)
            .setMaximizable(false)
            .add(keys.setAnchor(Anchor.CENTER))
            .setSize(90f, 130f)
            .setAnchor(Anchor.CENTER);
        return factory.anchorPanel().add(DoorThemes.closesScreen(window)).setAnchor(Anchor.FILL);
    }

    private boolean isRight(String code) {
        Minecraft minecraft = Minecraft.getInstance();
        DoorBlockEntity door = minecraft.level != null ? MalisisDoorBlock.getDoor(minecraft.level, pos) : null;
        return door != null && code.equals(door.getDescriptor().getCode());
    }

    private Text displayText() {
        return Text.of("_".repeat(MAX_DIGITS - entered.length()) + entered).color(DISPLAY_COLOR);
    }

    private void press(String key) {
        switch (key) {
            case "C" -> entered = "";
            case "V" -> {
                // A right code goes to the server, which checks it again and opens the door; a wrong one is cleared
                if (isRight(entered)) {
                    ClientPacketDistributor.sendToServer(new MDNetwork.EnterCode(pos, entered));
                    Minecraft.getInstance().gui.screen().onClose();
                    return;
                }
                entered = "";
            }
            default -> {
                if (entered.length() < MAX_DIGITS) {
                    entered += key;
                }
            }
        }
        display.setText(displayText());
    }
}
