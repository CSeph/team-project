package view;

import javax.swing.*;
import java.awt.*;

/**
 * A panel containing a label and a text field.
 */
class LabelTextPanel extends JPanel {
    LabelTextPanel(JLabel label, JTextField textField) {
        this.setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        textField.setPreferredSize(new Dimension(420, 40));
        textField.setMaximumSize(new Dimension(420, 40));
        textField.setAlignmentX(Component.LEFT_ALIGNMENT);

        this.add(label);
        this.add(Box.createVerticalStrut(8));
        this.add(textField);

        this.setAlignmentX(Component.CENTER_ALIGNMENT);
    }
}