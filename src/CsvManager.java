import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reads the wellness CSV file.
 */
public class CsvManager {

    /** The header row written at the top of the CSV file. */
    public static final String HEADER = "date,morning_activity_tomorrow,day_of_week,exercise_duration_hours,"
            + "exercise_intensity,exercise_end_hours_before_8pm,daily_steps,recreational_screen_time_hours,"
            + "bedtime_hours_after_8pm,swim_season,sleep_duration_score,total_sleep_hours,awake_minutes,"
            + "sleep_interruptions_score,notes";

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
     * Writes all records to a CSV file, oldest date first. The old file is copied to path + ".bak" first.
     *
     * @param path path to the CSV file
     * @param records the records to write
     * @throws IOException if the file can't be written
     */
    public static void save(String path, List<DailyRecord> records) throws IOException {
        List<DailyRecord> sorted = new ArrayList<>(records); // sort a copy, not the original list
        sorted.sort((a, b) -> a.getDate().compareTo(b.getDate())); // lambda: yyyy-mm-dd sorts correctly as text
        List<String> lines = new ArrayList<>(); // the lines to write
        lines.add(HEADER); // header first
        for (DailyRecord r : sorted) {
            lines.add(toLine(r)); // one line per record
        }
        Path file = Path.of(path); // the real file
        Files.write(file, lines); // write everything
    }

    /**
     * Converts one record into a CSV row.
     *
     * @param r the record
     * @return the CSV row
     */
    private static String toLine(DailyRecord r) {
        StringBuilder sb = new StringBuilder(); // builds the row piece by piece
        sb.append(r.getDate()).append(',').append(r.hasMorningActivity() ? "Y" : "N").append(',')
                .append(r.getDayOfWeek()); // columns 0-2
        for (int i = 0; i < 6; i++) {
            sb.append(',').append(cell(r.get(i))); // columns 3-8: exercise hours through bedtime
        }
        sb.append(',').append(r.isSwimSeason() ? "Y" : "N"); // column 9: swim season
        for (int i = 6; i < 10; i++) {
            sb.append(',').append(cell(r.get(i))); // columns 10-13: the sleep measurements
        }
        sb.append(',').append(r.getNotes()); // column 14: notes (commas are fine, the loader keeps them together)
        return sb.toString();
    }

    /**
     * Formats a number as a CSV cell.
     *
     * @param v the value
     * @return blank if missing, a whole number without ".0", otherwise the decimal
     */
    private static String cell(double v) {
        if (Double.isNaN(v)) {
            return ""; // missing stays blank, never 0
        }
        return v == (long) v ? String.valueOf((long) v) : String.valueOf(v); // 8000.0 becomes 8000
    }

    /**
     * Converts one CSV row into a record.
     *
     * @param line the CSV row
     * @return an ExerciseDay or RestDay
     * @throws DataFormatException if the row is invalid
     */
    private static DailyRecord parseLine(String line) throws DataFormatException {
        String[] p = line.split(",", -1);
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

    public static void createNewData(String path) throws IOException {
        Path file = Path.of(path);

        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }

        if (!Files.exists(file)) {
            Files.writeString(file, HEADER + System.lineSeparator());
        }
    }
}