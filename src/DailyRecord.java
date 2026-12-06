import java.util.Arrays;

/**
 * One day of habit and sleep data. Missing values are stored as NaN (never 0).
 * OOP PILLAR - ABSTRACTION: can't be created directly, only through its subclasses.
 */
public abstract class DailyRecord {

    /** Positions of the numeric fields in the values array. */
    public static final int EXERCISE_HOURS = 0, EXERCISE_INTENSITY = 1, EXERCISE_END = 2, STEPS = 3,
            SCREEN_HOURS = 4, BEDTIME = 5, SLEEP_SCORE = 6, SLEEP_HOURS = 7, AWAKE_MINUTES = 8,
            INTERRUPTIONS = 9;

    private static final String[] NAMES = {"exercise hours", "exercise intensity", "exercise end time",
            "steps", "screen hours", "bedtime", "sleep duration score", "total sleep hours",
            "awake minutes", "interruptions score"}; // same order as the constants above
    private static final double[] MAX = {12, 4, 16, 100000, 24, 5, 50, 24, 600, 20}; // largest allowed values

    // OOP PILLAR - ENCAPSULATION: all fields are private, only reachable through methods
    private final String date; // yyyy-mm-dd
    private final String dayOfWeek; // e.g. Monday
    private final boolean morningActivity; // activity before 9:30 AM tomorrow
    private final boolean swimSeason; // true from Nov 30 on
    private final String notes; // free text
    private final double[] values = new double[10]; // the 10 numeric fields

    /**
     * Creates a record with every numeric field blank.
     *
     * @param date the evening date (yyyy-mm-dd)
     * @param dayOfWeek day name
     * @param morningActivity true if something is scheduled before 9:30 AM tomorrow
     * @param swimSeason true if swim season is active
     * @param notes notes
     */
    protected DailyRecord(String date, String dayOfWeek, boolean morningActivity, boolean swimSeason,
                          String notes) {
        this.date = date; // store the date
        this.dayOfWeek = dayOfWeek; // store the day name
        this.morningActivity = morningActivity; // store Y/N as true/false
        this.swimSeason = swimSeason; // store swim flag
        this.notes = notes; // store notes
        Arrays.fill(values, Double.NaN); // start everything as missing
    }

    /**
     * Gets a label for this kind of day (each subclass overrides it).
     *
     * @return the label
     */
    public abstract String getCategory();

    /**
     * Gets a one line summary (each subclass overrides it).
     *
     * @return the summary
     */
    public abstract String describe();

    /**
     * Builds the summary text that every subclass reuses
     *
     * @return the shared summary
     */
    protected String summary() {
        return date + " " + dayOfWeek + " | steps " + show(values[STEPS]) + " | screen "
                + show(values[SCREEN_HOURS]) + " | bed " + show(values[BEDTIME]) + " | sleep score "
                + show(values[SLEEP_SCORE]) + " | interruptions " + show(values[INTERRUPTIONS]);
    }

    /**
     * Formats a number for display.
     *
     * @param v the value
     * @return "?" if missing, otherwise the number
     */
    protected static String show(double v) {
        return Double.isNaN(v) ? "?" : String.valueOf(v); // show ? instead of NaN
    }

    /**
     * Sets a numeric field
     *
     * @param field which field (use the constants, like STEPS)
     * @param value the value, or NaN for blank
     * @throws DataFormatException if the value is outside the allowed range
     */
    public void set(int field, double value) throws DataFormatException {
        double min = field == EXERCISE_INTENSITY ? 1 : 0; // intensity starts at 1, everything else at 0
        if (!Double.isNaN(value) && (value < min || value > MAX[field])) { // NaN means blank, so it's allowed
            throw new DataFormatException(NAMES[field] + " must be between " + min + " and "
                    + MAX[field] + " but was " + value);
        }
        values[field] = value; // valid, so store it
    }

    /**
     * Sets a numeric field from text (method OVERLOADING: same name, different parameter type).
     *
     * @param field which field
     * @param text the text, blank means missing
     * @throws DataFormatException if the text isn't a number or is out of range
     */
    public void set(int field, String text) throws DataFormatException {
        if (text.trim().isEmpty()) {
            set(field, Double.NaN); // blank stays missing, never 0
            return;
        }
        try {
            set(field, Double.parseDouble(text.trim())); // convert, then use the validating setter
        } catch (NumberFormatException e) {
            throw new DataFormatException(NAMES[field] + " must be a number but was '" + text + "'");
        }
    }

    /**
     * Gets a numeric field.
     *
     * @param field which field
     * @return the value, or NaN if missing
     */
    public double get(int field) {
        return values[field];
    }

    /**
     * Checks that both sleep outcomes were entered.
     *
     * @return true if morning data exists
     */
    public boolean hasMorningData() {
        return !Double.isNaN(values[SLEEP_SCORE]) && !Double.isNaN(values[INTERRUPTIONS]);
    }

    /** Gets the date. @return yyyy-mm-dd */
    public String getDate() { return date; }

    /** Gets the day name. @return the day of the week */
    public String getDayOfWeek() { return dayOfWeek; }

    /** Gets the morning-activity flag. @return true if an activity is scheduled before 9:30 AM tomorrow */
    public boolean hasMorningActivity() { return morningActivity; }

    /** Gets the swim-season flag. @return true if swim season is active */
    public boolean isSwimSeason() { return swimSeason; }

    /** Gets the notes. @return the notes text */
    public String getNotes() { return notes; }

    /**
     * A day with exercise.
     * OOP PILLAR - INHERITANCE: reuses all of DailyRecord's code.
     */
    public static class ExerciseDay extends DailyRecord {

        /**
         * Creates an exercise day.
         *
         * @param date the evening date
         * @param dayOfWeek day name
         * @param morningActivity true if something is scheduled before 9:30 AM tomorrow
         * @param swimSeason true if swim season is active
         * @param notes free-text notes
         */
        public ExerciseDay(String date, String dayOfWeek, boolean morningActivity, boolean swimSeason,
                           String notes) {
            super(date, dayOfWeek, morningActivity, swimSeason, notes); // reuse the parent constructor
        }

        @Override
        public String getCategory() {
            return "Exercise day";
        }

        @Override
        public String describe() {
            return "[Exercise] " + summary() + " | exercised " + show(get(EXERCISE_HOURS)) + "h"; // parent text + extra
        }
    }

    /**
     * A day without exercise.
     * OOP PILLAR - INHERITANCE: reuses all of DailyRecord's code.
     */
    public static class RestDay extends DailyRecord {

        /**
         * Creates a rest day.
         *
         * @param date the evening date
         * @param dayOfWeek day name
         * @param morningActivity true if something is scheduled before 9:30 AM tomorrow
         * @param swimSeason true if swim season is active
         * @param notes free-text notes
         */
        public RestDay(String date, String dayOfWeek, boolean morningActivity, boolean swimSeason,
                       String notes) {
            super(date, dayOfWeek, morningActivity, swimSeason, notes); // reuse the parent constructor
        }

        @Override
        public String getCategory() {
            return "Rest day";
        }

        @Override
        public String describe() {
            return "[Rest] " + summary(); // parent text only
        }
    }
}