package view;

import javax.swing.*;
import java.awt.*;

class LabelTextPanel extends JPanel {
    LabelTextPanel(JLabel label, JTextField textField) {
        this.setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Make the typing box wider.
        textField.setPreferredSize(new Dimension(510, 40));
        textField.setMaximumSize(new Dimension(510, 40));
        textField.setMinimumSize(new Dimension(510, 40));
        textField.setAlignmentX(Component.LEFT_ALIGNMENT);

        this.add(label);
        this.add(Box.createVerticalStrut(8));
        this.add(textField);

        this.setAlignmentX(Component.CENTER_ALIGNMENT);
    }
}