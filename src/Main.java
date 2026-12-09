import java.io.IOException;
import java.util.List;
import javax.swing.SwingUtilities;

/**
 * Main entry point for the Student Wellness Tracker.
 */
public class Main {

    /**
     * Starts the Student Wellness Tracker.
     *
     * @param args optional: path to the CSV file (default data/data.csv)
     */
    public static void main(String[] args) {
        System.out.println("Student Wellness Tracker"); // show the app name
        String path = args.length > 0 ? args[0] : "data/data.csv"; // command-line argument or default
        if (args.length > 1 && args[1].equals("analysis")) {
            SwingUtilities.invokeLater(() -> new Analysis(path));
            return;
    }
        if (args.length < 2 || !args[1].equals("text")) { // "text" as a second argument keeps the old printout
            try {
                CsvManager.createNewData(path);
                SwingUtilities.invokeLater(() -> new EntryWindow(path));
            } catch (IOException e) {
                System.out.println("Could not create the data file: " + e.getMessage());
            }
        return;
    }
        try {
            List<DailyRecord> records = CsvManager.load(path); // read the file
            int withMorning = 0; // days that have sleep data
            for (DailyRecord record : records) { // superclass reference
                System.out.println(record.describe()); // POLYMORPHISM: each subclass prints its own way
                if (record.hasMorningData()) {
                    withMorning++;
                }
            }
            System.out.println("Loaded " + records.size() + " days (" + withMorning + " with morning sleep data).");
        } catch (IOException | DataFormatException e) {
            System.out.println("Problem with the data file: " + e.getMessage()); // friendly, no crash
        }
    }
}