package view;

import interface_adapter.analyze.AnalyzeController;
import interface_adapter.analyze.AnalyzeState;
import interface_adapter.analyze.AnalyzeViewModel;
import interface_adapter.analyze.AnalyzeViewModelListener;
import interface_adapter.analyze.DetectionRow;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.util.List;


public class AnalyzeView extends JPanel implements AnalyzeViewModelListener {


    private static final Color NAVBAR = new Color(11, 23, 84);
    private static final Color BUTTON_BLUE = new Color(78, 123, 198);
    private static final Color PAGE = new Color(245, 245, 250);
    private static final Color BORDER_COLOR = new Color(225, 230, 238);

    private static final String[] COLUMNS = {"Start", "End", "Category", "Caption", "Matched", "Confidence", "Your setting"};

    private final AnalyzeViewModel viewModel;
    private final PlaybackPanel playbackPanel = new PlaybackPanel();
    private final JButton chooseButton = new JButton("Choose .srt file");
    private final JButton analyzeButton = new JButton("Analyze");
    private final JLabel fileLabel = UiTheme.label("No file chosen", Font.PLAIN, 13, UiTheme.MUTED);
    private final JLabel messageLabel = UiTheme.label(" ", Font.PLAIN, 14, UiTheme.MUTED);
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private AnalyzeController controller;
    private Runnable backAction = () -> { };
    private File chosenFile;

    public AnalyzeView(AnalyzeViewModel viewModel) {
        this.viewModel = viewModel;
        this.viewModel.addListener(this);

        setLayout(new BorderLayout());
        setBackground(PAGE);
        add(buildNavbar(), BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(PAGE);
        content.setBorder(BorderFactory.createEmptyBorder(25, 30, 30, 30));
        content.add(buildUploadCard(), BorderLayout.NORTH);
        content.add(buildResultsCard(), BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        analyzeButton.setEnabled(false);
        chooseButton.addActionListener(event -> chooseFile());
        analyzeButton.addActionListener(event -> analyze());

        stateChanged();
    }

    private JPanel buildNavbar() {
        JPanel navbar = new JPanel(new BorderLayout());
        navbar.setBackground(NAVBAR);
        navbar.setPreferredSize(new Dimension(400, 85));
        navbar.setBorder(BorderFactory.createEmptyBorder(15, 30, 15, 30));

        JLabel logo = UiTheme.label("Trigger", Font.BOLD, 24, Color.WHITE);

        JButton explore = new JButton("Explore");
        explore.setForeground(Color.WHITE);
        explore.setFont(UiTheme.font(Font.BOLD, 18));
        explore.setFocusPainted(false);
        explore.setBorderPainted(false);
        explore.setContentAreaFilled(false);
        explore.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        explore.addActionListener(event -> backAction.run());

        navbar.add(logo, BorderLayout.WEST);
        navbar.add(explore, BorderLayout.EAST);
        return navbar;
    }

    private JPanel buildUploadCard() {
        JPanel card = whiteCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel title = UiTheme.label("Analyze Uploaded Subtitles", Font.BOLD, 22, NAVBAR);
        JLabel subtitle = UiTheme.label(
                "Upload a subtitle file and we'll flag potential triggers from your trigger preferences.",
                Font.PLAIN, 14, UiTheme.MUTED);

        UiTheme.flatButton(chooseButton, NAVBAR, Color.WHITE);
        chooseButton.setBorderPainted(true);
        chooseButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(NAVBAR),
                BorderFactory.createEmptyBorder(7, 13, 7, 13)));
        UiTheme.flatButton(analyzeButton, Color.WHITE, BUTTON_BLUE);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.add(chooseButton);
        actions.add(analyzeButton);
        actions.add(fileLabel);

        card.add(leftAligned(title));
        card.add(Box.createVerticalStrut(6));
        card.add(leftAligned(subtitle));
        card.add(Box.createVerticalStrut(16));
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(actions);
        card.add(Box.createVerticalStrut(14));
        card.add(leftAligned(messageLabel));
        return card;
    }

    private JPanel buildResultsCard() {
        JTable table = new JTable(tableModel);
        table.setFont(UiTheme.font(Font.PLAIN, 13));
        table.setForeground(UiTheme.TEXT);
        table.setRowHeight(30);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER_COLOR);
        table.setSelectionBackground(UiTheme.BLUE_SOFT);
        table.setSelectionForeground(UiTheme.TEXT);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(3).setPreferredWidth(420);

        for (int i = 0; i < COLUMNS.length; i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(new PaddedRenderer());
        }

        JTableHeader header = table.getTableHeader();
        header.setFont(UiTheme.font(Font.BOLD, 13));
        header.setForeground(NAVBAR);
        header.setBackground(PAGE);
        header.setReorderingAllowed(false);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        scroll.getViewport().setBackground(Color.WHITE);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.font(Font.BOLD, 14));
        tabs.addTab("Potential Triggers", scroll);
        tabs.addTab("Playback Preview", playbackPanel);

        JPanel card = whiteCard();
        card.setLayout(new BorderLayout());
        card.add(tabs, BorderLayout.CENTER);
        return card;
    }

    private static JPanel whiteCard() {
        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                BorderFactory.createEmptyBorder(20, 24, 20, 24)));
        return card;
    }

    private static JPanel leftAligned(JLabel label) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(label);
        return row;
    }


    private static final class PaddedRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component cell = super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            return cell;
        }
    }

    public void setAnalyzeController(AnalyzeController controller) {
        this.controller = controller;
    }

    public void setBackAction(Runnable backAction) {
        this.backAction = backAction;
    }

    private void chooseFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Subtitle files (*.srt)", "srt"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            chosenFile = chooser.getSelectedFile();
            fileLabel.setText(chosenFile.getName());
            analyzeButton.setEnabled(true);
        }
    }

    private void analyze() {
        if (controller != null && chosenFile != null) {
            controller.execute(chosenFile.getAbsolutePath(), List.of());
        }
    }

    @Override
    public void stateChanged() {
        AnalyzeState state = viewModel.getState();

        tableModel.setRowCount(0);
        for (DetectionRow row : state.getRows()) {
            tableModel.addRow(new Object[] {row.getStart(), row.getEnd(), row.getCategory(),
                    row.getCaptionText(), row.getMatchedTerm(), row.getConfidence(), row.getResponse()});
        }

        playbackPanel.setTimeline(state.getTimeline());

        if (state.getError().isEmpty()) {
            messageLabel.setForeground(UiTheme.MUTED);
            messageLabel.setText(state.getMessage());
        } else {
            messageLabel.setForeground(UiTheme.ERROR);
            messageLabel.setText("Error: " + state.getError());
        }
    }
}