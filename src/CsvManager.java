import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the wellness CSV file.
 */
public class CsvManager {

    /**
     * Loads every record from a CSV file (the header row is skipped).
     *
     * @param path path to the CSV file
     * @return the records in file order
     * @throws IOException if the file can't be read
     * @throws DataFormatException if a row is invalid (the message names the line)
     */
    public static List<DailyRecord> load(String path) throws IOException, DataFormatException {
        List<DailyRecord> records = new ArrayList<>(); // ArrayList: grows as rows are added
        List<String> lines = Files.readAllLines(Path.of(path)); // read the whole file
        for (int i = 1; i < lines.size(); i++) { // start at 1 to skip the header
            if (lines.get(i).replace(",", "").trim().isEmpty()) {
                continue; // skip blank rows
            }
            try {
                records.add(parseLine(lines.get(i))); // convert the row to a record
            } catch (DataFormatException e) {
                throw new DataFormatException("Line " + (i + 1) + ": " + e.getMessage()); // say which line
            }
        }
        return records;
    }

    /**
     * Converts one CSV row into a record.
     *
     * @param line the CSV row
     * @return an ExerciseDay or RestDay
     * @throws DataFormatException if the row is invalid
     */
    private static DailyRecord parseLine(String line) throws DataFormatException {
        String[] p = line.split(",", 15); // limit 15: notes is last, so commas inside notes stay together
        if (p.length != 15) {
            throw new DataFormatException("expected 15 columns but found " + p.length);
        }
        if (!p[0].trim().matches("\\d{4}-\\d{2}-\\d{2}")) {
            throw new DataFormatException("bad date '" + p[0] + "' (use yyyy-mm-dd)");
        }
        String date = p[0].trim(); // first column
        boolean morning = p[1].trim().equalsIgnoreCase("Y"); // Y means true
        boolean swim = p[9].trim().equalsIgnoreCase("Y"); // Y means true
        String notes = p[14].replace("\"", "").trim(); // drop the quotes CSV puts around notes with commas
        DailyRecord r;
        if (p[3].trim().isEmpty()) {
            r = new DailyRecord.RestDay(date, p[2].trim(), morning, swim, notes); // blank hours = no exercise
        } else {
            r = new DailyRecord.ExerciseDay(date, p[2].trim(), morning, swim, notes); // has exercise hours
        }
        for (int i = 0; i < 10; i++) { // the 10 numeric fields
            r.set(i, p[i < 6 ? i + 3 : i + 4]); // columns 3-8, then 10-13 (column 9 is swim_season)
        }
        return r;
    }
}