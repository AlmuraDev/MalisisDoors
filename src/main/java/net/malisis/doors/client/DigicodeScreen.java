package net.malisis.doors.client;

import org.inspirenxe.strata.api.ComponentFactory;
import org.inspirenxe.strata.api.component.Component;
import org.inspirenxe.strata.api.control.button.Button;
import org.inspirenxe.strata.api.control.display.Label;
import org.inspirenxe.strata.api.control.window.Window;
import org.inspirenxe.strata.api.event.input.InputEvents;
import org.inspirenxe.strata.api.event.input.KeyEvent;
import org.inspirenxe.strata.api.input.Key;
import org.inspirenxe.strata.api.input.KeyAction;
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
 * a wrong code clears the display. As in 1.12.2 the keyboard works too: digits (top row or numpad) type, Backspace takes the last
 * digit off and Enter sends the code.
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
                // Not focusable: a clicked key would otherwise take Enter (and the typed keys) for itself
                line.add(factory.button(Text.of(key)).setSize(KEY, KEY).setFocusable(false).onEvent(Button.PRESSED, event -> press(key)));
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
        // Nothing here takes focus, so key presses go to the screen's root
        return factory.anchorPanel().add(DoorThemes.closesScreen(window)).setAnchor(Anchor.FILL).onEvent(InputEvents.KEY, this::keyPressed);
    }

    private void keyPressed(KeyEvent event) {
        if (event.isHandled() || event.action() == KeyAction.RELEASE) {
            return;
        }
        Key key = event.key();
        String digit = digit(key);
        if (digit != null) {
            press(digit);
        } else if (key == Key.BACKSPACE) {
            if (entered.isEmpty()) {
                return;
            }
            entered = entered.substring(0, entered.length() - 1);
            display.setText(displayText());
        } else if (key == Key.ENTER || key == Key.KP_ENTER) {
            press("V");
        } else {
            return;
        }
        event.consume();
    }

    private static String digit(Key key) {
        return switch (key) {
            case NUM_0, KP_0 -> "0";
            case NUM_1, KP_1 -> "1";
            case NUM_2, KP_2 -> "2";
            case NUM_3, KP_3 -> "3";
            case NUM_4, KP_4 -> "4";
            case NUM_5, KP_5 -> "5";
            case NUM_6, KP_6 -> "6";
            case NUM_7, KP_7 -> "7";
            case NUM_8, KP_8 -> "8";
            case NUM_9, KP_9 -> "9";
            default -> null;
        };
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
