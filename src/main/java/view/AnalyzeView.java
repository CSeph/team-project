package view;

import interface_adapter.analyze.AnalyzeController;
import interface_adapter.analyze.AnalyzeState;
import interface_adapter.analyze.AnalyzeViewModel;
import interface_adapter.analyze.AnalyzeViewModelListener;
import interface_adapter.analyze.DetectionRow;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.util.List;


public class AnalyzeView extends JPanel implements AnalyzeViewModelListener {

    private static final String[] COLUMNS = {"Start", "End", "Category", "Caption", "Matched", "Confidence"};
    private static final Color ERROR_COLOR = new Color(177, 28, 28);

    private final AnalyzeViewModel viewModel;
    private final JButton chooseButton = new JButton("Choose .srt file...");
    private final JButton analyzeButton = new JButton("Analyze");
    private final JButton backButton = new JButton("Back");
    private final JLabel fileLabel = new JLabel("No file chosen");
    private final JLabel messageLabel = new JLabel(" ");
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

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(backButton);
        buttons.add(chooseButton);
        buttons.add(analyzeButton);
        buttons.add(fileLabel);

        JPanel north = new JPanel(new GridLayout(0, 1));
        north.add(new JLabel("Analyze Uploaded Subtitles"));
        north.add(buttons);
        north.add(messageLabel);
        add(north, BorderLayout.NORTH);

        JTable table = new JTable(tableModel);
        table.getColumnModel().getColumn(3).setPreferredWidth(400);
        add(new JScrollPane(table), BorderLayout.CENTER);

        analyzeButton.setEnabled(false);
        chooseButton.addActionListener(event -> chooseFile());
        analyzeButton.addActionListener(event -> analyze());
        backButton.addActionListener(event -> backAction.run());

        stateChanged();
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
                    row.getCaptionText(), row.getMatchedTerm(), row.getConfidence()});
        }

        if (state.getError().isEmpty()) {
            messageLabel.setForeground(Color.DARK_GRAY);
            messageLabel.setText(state.getMessage());
        } else {
            messageLabel.setForeground(ERROR_COLOR);
            messageLabel.setText("Error: " + state.getError());
        }
    }
}