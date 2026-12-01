package net.malisis.doors.client;

import java.util.ArrayList;
import java.util.List;

import org.inspirenxe.strata.api.ComponentFactory;
import org.inspirenxe.strata.api.component.Component;
import org.inspirenxe.strata.api.control.attribute.item.Selection;
import org.inspirenxe.strata.api.control.attribute.text.TextInput;
import org.inspirenxe.strata.api.control.button.Button;
import org.inspirenxe.strata.api.control.button.CheckBox;
import org.inspirenxe.strata.api.control.button.CheckState;
import org.inspirenxe.strata.api.control.collection.ComboBox;
import org.inspirenxe.strata.api.control.display.Label;
import org.inspirenxe.strata.api.control.field.TextBox;
import org.inspirenxe.strata.api.layout.Anchor;
import org.inspirenxe.strata.api.layout.AnchorPanel;
import org.inspirenxe.strata.api.control.window.Window;
import org.inspirenxe.strata.api.text.Text;
import org.inspirenxe.strata.minecraft.MenuPanel;

import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.block.BigDoorBlock;
import net.malisis.doors.factory.DoorFactoryBlockEntity;
import net.malisis.doors.factory.DoorFactoryMenu;
import net.malisis.doors.factory.FactorySettings;
import net.malisis.doors.movement.DoorMovements;
import net.malisis.doors.network.MDNetwork;
import net.malisis.doors.sound.DoorSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The door factory's screen (1.12.2: DoorFactoryGui): its settings on the left, its slots and the player's inventory on the right.
 * Each change goes to the server; the button makes or modifies the doors, or says why it can't.
 */
public final class DoorFactoryScreen {
    /** Controls are 16 high, like Almura's; rows are 18 apart. */
    private static final float ROW = 16f, ROW_STEP = 18f, LABEL_WIDTH = 104f, FIELD_WIDTH = 110f, FIELD_X = LABEL_WIDTH + 4f, GAP = 10f;
    // The window's frame and title bar take more than they seem: room for them, so the bottom row isn't cut off
    private static final float PADDING = 6f, TITLE_HEIGHT = 20f;
    private static final int PROBLEM_COLOR = 0xFFFF5555;
    /** A checkbox's box as tall as its text, like Almura's (Strata's is the text's height plus 8). */
    private static final float CHECKBOX_SIZE = 9f;

    private final DoorFactoryMenu menu;
    private ComboBox<Boolean> mode;
    private ComboBox<String> movement, sound, wood;
    private ComboBox<RedstoneBehavior> redstone;
    private TextBox openingTime, autoCloseTime, code;
    private CheckBox doubleDoor, proximity;
    private Label problem;

    private DoorFactoryScreen(DoorFactoryMenu menu) {
        this.menu = menu;
    }

    public static Component<?> build(ComponentFactory factory, DoorFactoryMenu menu, MenuPanel slots) {
        return new DoorFactoryScreen(menu).build(factory, slots);
    }

    private static Text text(String key) {
        return Text.of(I18n.get(key));
    }

    private Component<?> build(ComponentFactory factory, MenuPanel slots) {
        FactorySettings settings = currentSettings();

        mode = factory.<Boolean>comboBox(create -> text(create ? "gui.malisisdoors.door_factory.create" : "gui.malisisdoors.door_factory.modify"));
        mode.setItems(List.of(true, false));
        mode.select(settings.create() ? 0 : 1);

        // An empty movement or sound keeps a modified door's own
        List<String> movements = new ArrayList<>(List.of(""));
        // Only a two-block door's movements: the others belong to their own blocks
        movements.addAll(DoorMovements.doorMovementIds());
        movement = factory.<String>comboBox(id -> text(id.isEmpty() ? "gui.malisisdoors.door_factory.own" : "door_movement.malisisdoors." + id));
        movement.setItems(movements);
        movement.select(Math.max(0, movements.indexOf(settings.movement())));

        List<String> sounds = new ArrayList<>(List.of(""));
        sounds.addAll(DoorSounds.ids());
        sound = factory.<String>comboBox(id -> text(id.isEmpty() ? "gui.malisisdoors.door_factory.own" : "door_sound.malisisdoors." + id));
        sound.setItems(sounds);
        sound.select(Math.max(0, sounds.indexOf(settings.sound())));

        openingTime = factory.textBox().setMaxLength(4).setText(Integer.toString(settings.openingTime()));
        autoCloseTime = factory.textBox().setMaxLength(5).setText(Integer.toString(settings.autoCloseTime()));

        redstone = factory.<RedstoneBehavior>comboBox(behavior -> text("gui.malisisdoors.door_factory.redstone." + behavior.name().toLowerCase()));
        redstone.setItems(List.of(RedstoneBehavior.values()));
        redstone.select(settings.redstone().ordinal());

        doubleDoor = factory.checkBox(text("gui.malisisdoors.door_factory.double_door")).setBoxSize(CHECKBOX_SIZE)
            .setState(settings.doubleDoor() ? CheckState.CHECKED : CheckState.UNCHECKED);
        proximity = factory.checkBox(text("gui.malisisdoors.door_factory.proximity")).setBoxSize(CHECKBOX_SIZE)
            .setState(settings.proximity() ? CheckState.CHECKED : CheckState.UNCHECKED);

        code = factory.textBox().setMaxLength(6).setText(settings.code());

        List<String> woods = new ArrayList<>(List.of(""));
        woods.addAll(BigDoorBlock.WOODS);
        wood = factory.<String>comboBox(id -> text(id.isEmpty() ? "gui.malisisdoors.door_factory.wood_around" : "gui.malisisdoors.door_factory.wood." + id));
        wood.setItems(woods);
        wood.select(Math.max(0, woods.indexOf(settings.wood())));

        mode.onEvent(Selection.SELECTED, event -> send());
        movement.onEvent(Selection.SELECTED, event -> send());
        sound.onEvent(Selection.SELECTED, event -> send());
        redstone.onEvent(Selection.SELECTED, event -> send());
        wood.onEvent(Selection.SELECTED, event -> send());
        openingTime.onEvent(TextInput.EDITED, event -> send());
        autoCloseTime.onEvent(TextInput.EDITED, event -> send());
        code.onEvent(TextInput.EDITED, event -> send());
        doubleDoor.onEvent(CheckBox.CHANGED, event -> send());
        proximity.onEvent(CheckBox.CHANGED, event -> send());

        problem = factory.label(Text.of("").color(PROBLEM_COLOR));
        Button create = factory.button(text("gui.malisisdoors.door_factory.button")).onEvent(Button.PRESSED, event -> create());

        // Fixed places, like Almura's windows: a label and its field on each row, the slots on the right
        AnchorPanel content = factory.anchorPanel();
        int row = 0;
        row = field(factory, content, row, "gui.malisisdoors.door_factory.mode", mode);
        row = field(factory, content, row, "gui.malisisdoors.door_factory.movement", movement);
        row = field(factory, content, row, "gui.malisisdoors.door_factory.sound", sound);
        row = field(factory, content, row, "gui.malisisdoors.door_factory.opening_time", openingTime);
        row = field(factory, content, row, "gui.malisisdoors.door_factory.auto_close_time", autoCloseTime);
        row = field(factory, content, row, "gui.malisisdoors.door_factory.redstone", redstone);
        content.add(doubleDoor.setSize(LABEL_WIDTH, ROW).setAnchor(Anchor.TOP_LEFT).setMargin(0f, row * ROW_STEP, 0f, 0f));
        content.add(proximity.setSize(FIELD_WIDTH, ROW).setAnchor(Anchor.TOP_LEFT).setMargin(FIELD_X, row * ROW_STEP, 0f, 0f));
        row++;
        row = field(factory, content, row, "gui.malisisdoors.door_factory.code", code);
        row = field(factory, content, row, "gui.malisisdoors.door_factory.wood", wood);
        content.add(create.setSize(FIELD_WIDTH, ROW).setAnchor(Anchor.TOP_LEFT).setMargin(FIELD_X, row * ROW_STEP + 4f, 0f, 0f));
        row++;
        content.add(problem.setSize(FIELD_X + FIELD_WIDTH, ROW).setAnchor(Anchor.TOP_LEFT).setMargin(0f, row * ROW_STEP + 6f, 0f, 0f));
        float propertiesHeight = (row + 1) * ROW_STEP + 6f;

        float slotsX = FIELD_X + FIELD_WIDTH + GAP;
        float slotsY = 4f;
        content.add(slots.setAnchor(Anchor.TOP_LEFT).setMargin(slotsX, slotsY, 0f, 0f));
        // Each slot named where it is (the menu's slot positions, see DoorFactoryMenu)
        slotLabel(factory, content, "gui.malisisdoors.door_factory.slot.frame", slotsX + 28f, slotsY + 22f);
        slotLabel(factory, content, "gui.malisisdoors.door_factory.slot.top", slotsX + 28f, slotsY + 40f);
        slotLabel(factory, content, "gui.malisisdoors.door_factory.slot.bottom", slotsX + 28f, slotsY + 58f);
        slotLabel(factory, content, "gui.malisisdoors.door_factory.slot.edit", slotsX + 80f, slotsY + 26f);
        slotLabel(factory, content, "gui.malisisdoors.door_factory.slot.output", slotsX + 148f, slotsY + 26f);
        slotLabel(factory, content, "gui.malisisdoors.door_factory.slot.inventory", slotsX + 8f, slotsY + 73f);

        Minecraft minecraft = Minecraft.getInstance();
        float width = slotsX + DoorFactoryMenu.WIDTH + 2 * PADDING;
        float height = Math.max(propertiesHeight, slotsY + DoorFactoryMenu.HEIGHT) + TITLE_HEIGHT + 2 * PADDING;
        Window window = factory.window(text("block.malisisdoors.door_factory"))
            .setMovable(true)
            .setResizable(false)
            .setCollapsible(false)
            .setMaximizable(false)
            .add(content.setAnchor(Anchor.FILL))
            .setSize(Math.min(width, minecraft.getWindow().getGuiScaledWidth()), Math.min(height, minecraft.getWindow().getGuiScaledHeight()))
            .setAnchor(Anchor.CENTER);
        return factory.anchorPanel().add(DoorThemes.closesScreen(window)).setAnchor(Anchor.FILL);
    }

    private static void slotLabel(ComponentFactory factory, AnchorPanel content, String key, float x, float y) {
        content.add(factory.label(text(key)).setTextScale(0.75f).setAnchor(Anchor.TOP_LEFT).setMargin(x, y, 0f, 0f));
    }

    /**
     * Adds a row: the label, and its field to the right of it.
     *
     * @return the next row
     */
    private static int field(ComponentFactory factory, AnchorPanel content, int row, String key, Component<?> field) {
        float y = row * ROW_STEP;
        content.add(factory.label(text(key)).setAnchor(Anchor.TOP_LEFT).setMargin(0f, y + 4f, 0f, 0f));
        content.add(field.setSize(FIELD_WIDTH, ROW).setAnchor(Anchor.TOP_LEFT).setMargin(FIELD_X, y, 0f, 0f));
        return row + 1;
    }

    /**
     * The factory's settings as the client knows them (sent with the factory's block entity).
     */
    private FactorySettings currentSettings() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null && minecraft.level.getBlockEntity(menu.getPos()) instanceof DoorFactoryBlockEntity factory
            ? factory.getSettings() : FactorySettings.DEFAULT;
    }

    private FactorySettings readSettings() {
        return new FactorySettings(mode.selected().orElse(true), movement.selected().orElse(""), sound.selected().orElse(""),
            parse(openingTime.text(), 0), parse(autoCloseTime.text(), 0), redstone.selected().orElse(RedstoneBehavior.STANDARD),
            doubleDoor.state() == CheckState.CHECKED, proximity.state() == CheckState.CHECKED, code.text().replaceAll("[^0-9]", ""),
            wood.selected().orElse(""));
    }

    private static int parse(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /**
     * Sends the settings to the server, and keeps the client's copy up to date for the next check.
     */
    private void send() {
        FactorySettings settings = readSettings();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getBlockEntity(menu.getPos()) instanceof DoorFactoryBlockEntity factory) {
            factory.setSettings(settings);
        }
        ClientPacketDistributor.sendToServer(new MDNetwork.FactorySettingsChanged(menu.getPos(), settings));
        problem.setText(Text.of("").color(PROBLEM_COLOR));
    }

    private void create() {
        String reason = DoorFactoryBlockEntity.getCreateProblem(readSettings(), menu.getContainer());
        problem.setText(Text.of(reason == null ? "" : I18n.get(reason)).color(PROBLEM_COLOR));
        if (reason == null) {
            ClientPacketDistributor.sendToServer(new MDNetwork.CreateDoor(menu.getPos()));
        }
    }
}
