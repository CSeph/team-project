package view;

import java.awt.Component;
import java.awt.Dimension;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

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
