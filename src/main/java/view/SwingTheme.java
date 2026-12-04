package view;

import java.util.List;

import javax.swing.UIDefaults;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.metal.MetalLookAndFeel;
import javax.swing.plaf.metal.OceanTheme;

/** Shared colors for the Swing application. */
public final class SwingTheme extends OceanTheme {
    static final ColorUIResource PAGE = new ColorUIResource(0xF0F4F8);
    static final ColorUIResource SURFACE = new ColorUIResource(0xFFFFFF);
    static final ColorUIResource INK = new ColorUIResource(0x15263C);
    static final ColorUIResource MUTED = new ColorUIResource(0x495C71);
    static final ColorUIResource EDGE = new ColorUIResource(0xD8E2ED);
    static final ColorUIResource ACCENT = new ColorUIResource(0x214DA0);
    static final ColorUIResource TINT = new ColorUIResource(0xE7EFFD);

    private SwingTheme() {
    }

    public static void install() {
        MetalLookAndFeel.setCurrentTheme(new SwingTheme());
        try {
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (UnsupportedLookAndFeelException exception) {
            throw new IllegalStateException("The Swing theme could not be loaded.", exception);
        }
    }

    @Override
    public void addCustomEntriesToTable(UIDefaults defaults) {
        super.addCustomEntriesToTable(defaults);
        List<Object> buttonGradient = List.of(0.35, 0.0, TINT, SURFACE, EDGE);
        defaults.putDefaults(new Object[] {
            "Panel.background", PAGE,
            "OptionPane.background", PAGE,
            "Viewport.background", PAGE,
            "Label.foreground", INK,
            "Button.foreground", INK,
            "Button.background", TINT,
            "Button.gradient", buttonGradient,
            "ToggleButton.gradient", buttonGradient,
            "RadioButton.foreground", INK,
            "CheckBox.foreground", INK,
            "TitledBorder.titleColor", INK,
            "TextField.background", SURFACE,
            "PasswordField.background", SURFACE,
            "TextArea.background", SURFACE,
            "List.background", SURFACE,
            "List.selectionBackground", TINT,
            "List.selectionForeground", INK,
            "ComboBox.selectionBackground", TINT,
            "ComboBox.selectionForeground", INK
        });
    }

    @Override
    protected ColorUIResource getPrimary1() {
        return ACCENT;
    }

    @Override
    protected ColorUIResource getPrimary2() {
        return EDGE;
    }

    @Override
    protected ColorUIResource getPrimary3() {
        return TINT;
    }

    @Override
    protected ColorUIResource getSecondary3() {
        return PAGE;
    }

    @Override
    protected ColorUIResource getBlack() {
        return INK;
    }
}
