import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.*;

/**
 * The data-entry window. Fill it in the morning for the night before: evening habits and sleep data together.
 */
public class EntryWindow extends JFrame {

    private static final String SWIM_START = "2026-11-30"; // swim season began on this date
    private static final String[] LABELS = {"Exercise hours (blank if none, e.g. 0.5)", "Exercise intensity (1-4)",
            "Exercise finished (hours before 8 PM)", "Daily steps", "Screen time before bed (hours)",
            "Bedtime (hours after 8 PM; 10 PM = 2)", "Sleep duration score (0-50)", "Total time asleep (hours)",
            "Awake time (minutes)", "Sleep interruptions score (0-20)"}; // same order as DailyRecord's constants

    private final String path; // the CSV file this window edits
    private List<DailyRecord> records = new ArrayList<>(); // all days currently in the file

    private final JTextField dateField = new JTextField(LocalDate.now().minusDays(1).toString()); // defaults to yesterday
    private final JCheckBox morningActivityBox = new JCheckBox("Yes"); // activity before 9:30 AM the morning after the date
    private final JTextField[] boxes = new JTextField[10]; // one text box per numeric field
    private final JComboBox<String> intensityBox = new JComboBox<>(new String[]{"", "1", "2", "3", "4"}); // replaces box 1
    private final JTextArea notesArea = new JTextArea(3, 20); // free-text notes

    /**
     * Opens the window.
     *
     * @param path path to the CSV file
     */
    public EntryWindow(String path) {
        super("Student Wellness Tracker - Data Entry"); // window title
        this.path = path; // remember the file
        loadRecords(); // read the existing data

        JPanel eveningPanel = new JPanel(new GridLayout(0, 2, 6, 6)); // two columns: label, input
        eveningPanel.setBorder(BorderFactory.createTitledBorder("Night before (evening information)"));
        JPanel morningPanel = new JPanel(new GridLayout(0, 2, 6, 6));
        morningPanel.setBorder(BorderFactory.createTitledBorder("This morning (sleep data from your Apple Watch)"));

        eveningPanel.add(new JLabel("Date of the evening (yyyy-mm-dd)"));
        eveningPanel.add(dateField);
        eveningPanel.add(new JLabel("Activity before 9:30 AM next morning"));
        eveningPanel.add(morningActivityBox);
        for (int i = 0; i < 10; i++) { // fields 0-5 are evening, 6-9 are sleep
            boxes[i] = new JTextField();
            JPanel target = i < 6 ? eveningPanel : morningPanel; // which box this field goes in
            target.add(new JLabel(LABELS[i]));
            if (i == DailyRecord.EXERCISE_INTENSITY) {
                target.add(intensityBox); // dropdown instead of a text box
            } else {
                target.add(boxes[i]);
            }
        }

        JPanel forms = new JPanel(); // stacks the two boxes vertically
        forms.setLayout(new BoxLayout(forms, BoxLayout.Y_AXIS));
        forms.add(eveningPanel);
        forms.add(morningPanel);

        JScrollPane notesScroll = new JScrollPane(notesArea); // scrollbars for long notes
        notesScroll.setBorder(BorderFactory.createTitledBorder("Notes (unusual circumstances)"));
        JPanel center = new JPanel(new BorderLayout(6, 6));
        center.add(forms, BorderLayout.NORTH);
        center.add(notesScroll, BorderLayout.CENTER);

        JLabel intro = new JLabel("<html>Fill this in the <b>morning</b> for the <b>night before</b>. "
                + "The date defaults to yesterday. A blank box means 'not recorded'.</html>");
        JButton saveButton = new JButton("Save entry");
        saveButton.addActionListener(e -> save()); // lambda: runs when the button is clicked

        JPanel root = new JPanel(new BorderLayout(6, 6));
        root.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8)); // padding around the edges
        root.add(intro, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(saveButton, BorderLayout.SOUTH);
        add(root);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // closing the window ends the program
        setSize(580, 780);
        setLocationRelativeTo(null); // center on screen
        setVisible(true);
    }

    /** Loads the CSV if it exists; quits on a bad file so a save can't overwrite it. */
    private void loadRecords() {
        if (!Files.exists(Path.of(path))) {
            return; // no file yet, a new one is created on the first save
        }
        try {
            records = CsvManager.load(path); // read all days
        } catch (IOException | DataFormatException e) {
            JOptionPane.showMessageDialog(null, "Couldn't open " + path + ":\n" + e.getMessage()
                    + "\n\nNothing was changed.", "Problem with the data file", JOptionPane.ERROR_MESSAGE);
            System.exit(0); // quit so a save can't overwrite the file
        }
    }

    /** Checks the form, builds the day, and saves the file. */
    private void save() {
        String date = dateField.getText().trim(); // the evening being logged
        String dayName;
        try {
            dayName = LocalDate.parse(date).getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH); // also checks the date is real
        } catch (DateTimeParseException e) {
            showError("The date must look like 2026-12-06 (year-month-day).");
            return;
        }
        String hours = boxes[DailyRecord.EXERCISE_HOURS].getText().trim(); // blank means no exercise
        if (hours.matches("0+(\\.0*)?")) {
            showError("Leave exercise hours blank if you did not exercise (don't type 0).");
            return;
        }
        if (hours.isEmpty() && (!text(DailyRecord.EXERCISE_INTENSITY).isEmpty()
                || !boxes[DailyRecord.EXERCISE_END].getText().trim().isEmpty())) {
            showError("Exercise intensity and finish time need exercise hours. Add the hours, or clear those two.");
            return;
        }
        DailyRecord old = findRecord(date); // an existing entry for this date, if any
        if (old != null && JOptionPane.showConfirmDialog(this, "There is already an entry for " + date
                + ". Replace it?", "Replace entry?", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return; // user chose not to replace it
        }
        boolean morning = morningActivityBox.isSelected(); // activity the next morning?
        boolean swim = date.compareTo(SWIM_START) >= 0; // swim season starts Nov 30
        String notes = notesArea.getText().trim().replace("\n", " ").replace("\"", "'"); // keep notes on one line
        DailyRecord r;
        if (hours.isEmpty()) {
            r = new DailyRecord.RestDay(date, dayName, morning, swim, notes); // no exercise
        } else {
            r = new DailyRecord.ExerciseDay(date, dayName, morning, swim, notes); // exercised
        }
        try {
            for (int i = 0; i < 10; i++) {
                r.set(i, text(i)); // validating setter rejects bad values
            }
        } catch (DataFormatException e) {
            showError(e.getMessage()); // friendly message, nothing was changed
            return;
        }
        if (old != null) {
            records.remove(old); // swap the old entry for the new one
        }
        records.add(r);
        if (!saveFile()) {
            records.remove(r); // it didn't reach the file, so undo
            if (old != null) {
                records.add(old);
            }
            return;
        }
        JOptionPane.showMessageDialog(this, "Saved entry for " + date + " (" + dayName + ").");
        clearFields();
    }

    /**
     * Gets what was typed (or chosen) for a numeric field.
     *
     * @param field the field number (DailyRecord's constants)
     * @return the text
     */
    private String text(int field) {
        if (field == DailyRecord.EXERCISE_INTENSITY) {
            return (String) intensityBox.getSelectedItem(); // from the dropdown
        }
        return boxes[field].getText(); // from the text box
    }

    /**
     * Finds the record for a date.
     *
     * @param date yyyy-mm-dd
     * @return the record, or null if there isn't one
     */
    private DailyRecord findRecord(String date) {
        for (DailyRecord r : records) { // for-each over all days
            if (r.getDate().equals(date)) {
                return r;
            }
        }
        return null;
    }

    /**
     * Writes the CSV file.
     *
     * @return true if it saved, false if an error popup was shown
     */
    private boolean saveFile() {
        try {
            CsvManager.save(path, records);
            return true;
        } catch (IOException e) {
            showError("Couldn't save the file: " + e.getMessage());
            return false;
        }
    }

    /** Resets every field for the next entry. */
    private void clearFields() {
        dateField.setText(LocalDate.now().minusDays(1).toString());
        morningActivityBox.setSelected(false);
        for (JTextField box : boxes) {
            box.setText("");
        }
        intensityBox.setSelectedIndex(0);
        notesArea.setText("");
    }

    /**
     * Shows a friendly error popup.
     *
     * @param message what to tell the user
     */
    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Please check your entry", JOptionPane.ERROR_MESSAGE);
    }
}