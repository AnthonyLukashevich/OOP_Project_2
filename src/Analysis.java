import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.TreeSet;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

public class Analysis extends JFrame {

    private final List<DailyRecord> records;
    private final JComboBox<String> graphChoice;
    private final JPanel graphPanel;

    public Analysis(String path) {
        super("Student Wellness Tracker - Analysis");

        try {
            records = CsvManager.load(path);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Could not load data: " + e.getMessage());
            throw new RuntimeException("Could not load analysis data.", e);
        }

        records.sort((a, b) -> a.getDate().compareTo(b.getDate()));

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(900, 650);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JTextArea statistics = new JTextArea(getStatistics());
        statistics.setEditable(false);
        statistics.setFont(new Font("Monospaced", Font.PLAIN, 13));

        JScrollPane statisticsScroll = new JScrollPane(statistics);
        statisticsScroll.setPreferredSize(new Dimension(350, 600));

        String[] graphOptions = {
            "Sleep score",
            "Sleep hours",
            "Awake minutes",
            "Interruptions",
            "Steps",
            "Screen time",
            "Exercise hours",
            "Interruptions average by swim season",
            "Duration average by day of week"
        };

        graphChoice = new JComboBox<>(graphOptions);

        graphPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawGraph((Graphics2D) g, getWidth(), getHeight());
            }
        };

        graphPanel.setBackground(Color.WHITE);

        JPanel graphArea = new JPanel(new BorderLayout(5, 5));
        graphArea.add(graphChoice, BorderLayout.NORTH);
        graphArea.add(graphPanel, BorderLayout.CENTER);

        graphChoice.addActionListener(e -> graphPanel.repaint());

        add(statisticsScroll, BorderLayout.WEST);
        add(graphArea, BorderLayout.CENTER);

        setVisible(true);
    }

    private String getStatistics() {
        StringBuilder result = new StringBuilder();

        result.append("BASIC STATISTICS\n\n");
        result.append("Days recorded: ").append(records.size()).append("\n\n");

        result.append("AVERAGES\n\n");
        addAverage(result, "Exercise hours", DailyRecord.EXERCISE_HOURS);
        addAverage(result, "Steps", DailyRecord.STEPS);
        addAverage(result, "Screen time", DailyRecord.SCREEN_HOURS);
        addAverage(result, "Bedtime", DailyRecord.BEDTIME);
        addAverage(result, "Sleep score", DailyRecord.SLEEP_SCORE);
        addAverage(result, "Sleep hours", DailyRecord.SLEEP_HOURS);
        addAverage(result, "Awake minutes", DailyRecord.AWAKE_MINUTES);
        addAverage(result, "Interruptions", DailyRecord.INTERRUPTIONS);

        DailyRecord best = null;
        DailyRecord worst = null;

        for (DailyRecord r : records) {
            double score = r.get(DailyRecord.SLEEP_SCORE);

            if (Double.isNaN(score)) {
                continue;
            }

            if (best == null || score > best.get(DailyRecord.SLEEP_SCORE)) {
                best = r;
            }

            if (worst == null || score < worst.get(DailyRecord.SLEEP_SCORE)) {
                worst = r;
            }
        }

        result.append("\nBEST AND WORST SLEEP SCORES\n\n");

        if (best == null) {
            result.append("No sleep score data available.\n");
        } else {
            result.append("Best: ").append(best.getDate())
                    .append(" (").append(best.get(DailyRecord.SLEEP_SCORE)).append(")\n");
            result.append("Worst: ").append(worst.getDate())
                    .append(" (").append(worst.get(DailyRecord.SLEEP_SCORE)).append(")\n");
        }

        result.append("\nCORRELATIONS\n\n");
        addCorrelation(result, "Exercise and sleep score",
                DailyRecord.EXERCISE_HOURS, DailyRecord.SLEEP_SCORE);
        addCorrelation(result, "Screen time and sleep score",
                DailyRecord.SCREEN_HOURS, DailyRecord.SLEEP_SCORE);
        addCorrelation(result, "Bedtime and sleep hours",
                DailyRecord.BEDTIME, DailyRecord.SLEEP_HOURS);

        HashMap<String, List<Double>> groups = new HashMap<>();
        groups.put("Exercise days", new ArrayList<>());
        groups.put("Rest days", new ArrayList<>());

        for (DailyRecord r : records) {
            double score = r.get(DailyRecord.SLEEP_SCORE);

            if (!Double.isNaN(score)) {
                String category = r.getCategory().equals("Exercise day")
                        ? "Exercise days" : "Rest days";
                groups.get(category).add(score);
            }
        }

        result.append("\nEXERCISE VS. REST DAYS\n\n");

        for (String category : groups.keySet()) {
            List<Double> scores = groups.get(category);
            double total = 0;

            for (double score : scores) {
                total += score;
            }

            double avg = scores.isEmpty() ? Double.NaN : total / scores.size();

            result.append(category).append(": ")
                    .append(String.format("%.2f", avg))
                    .append(" (n=").append(scores.size()).append(")\n");
        }

        HashSet<String> weekdays = new HashSet<>();

        for (DailyRecord r : records) {
            weekdays.add(r.getDayOfWeek());
        }

        result.append("\nUnique weekdays recorded: ").append(weekdays.size()).append("\n");

        TreeSet<String> dates = new TreeSet<>();

        for (DailyRecord r : records) {
            dates.add(r.getDate());
        }

        result.append("Recorded dates: ");

        Iterator<String> iterator = dates.iterator();

        while (iterator.hasNext()) {
            result.append(iterator.next());

            if (iterator.hasNext()) {
                result.append(", ");
            }
        }

        long morningActivityDays = records.stream()
                .filter(r -> r.hasMorningActivity())
                .count();

        result.append("\nDays with morning activity: ").append(morningActivityDays);

        return result.toString();
    }

    private void addAverage(StringBuilder result, String label, int field) {
        double total = 0;
        int count = 0;

        for (DailyRecord r : records) {
            double value = r.get(field);

            if (!Double.isNaN(value)) {
                total += value;
                count++;
            }
        }

        result.append(label).append(": ");

        if (count == 0) {
            result.append("No data\n");
        } else {
            result.append(String.format("%.2f", total / count))
                    .append(" (n=").append(count).append(")\n");
        }
    }

    private void addCorrelation(StringBuilder result, String label, int xField, int yField) {
        double r = correlation(xField, yField);

        result.append(label).append(": ");

        if (Double.isNaN(r)) {
            result.append("Not enough data to calculate correlation.\n");
            return;
        }

        double strength = Math.abs(r);

        if (strength < 0.1) {
            result.append("There is little to no linear relationship");
        } else {
            if (strength < 0.3) {
                result.append("There is a weak ");
            } else if (strength < 0.7) {
                result.append("There is a moderate ");
            } else {
                result.append("There is a strong ");
            }

            result.append(r > 0 ? "positive" : "negative")
                    .append(" linear relationship");
        }

        result.append(" (r = ")
                .append(String.format("%.3f", r))
                .append(").\n");
    }

    private double correlation(int xField, int yField) {
        double sumX = 0;
        double sumY = 0;
        double sumXX = 0;
        double sumYY = 0;
        double sumXY = 0;
        int count = 0;

        for (DailyRecord r : records) {
            double x = r.get(xField);
            double y = r.get(yField);

            if (Double.isNaN(x) || Double.isNaN(y)) {
                continue;
            }

            sumX += x;
            sumY += y;
            sumXX += x * x;
            sumYY += y * y;
            sumXY += x * y;
            count++;
        }

        double denominator = Math.sqrt(
                (count * sumXX - sumX * sumX) *
                (count * sumYY - sumY * sumY)
        );

        if (count < 2 || denominator == 0) {
            return Double.NaN;
        }

        return (count * sumXY - sumX * sumY) / denominator;
    }

    private void drawGraph(Graphics2D g, int width, int height) {
        String selected = (String) graphChoice.getSelectedItem();
        int field = DailyRecord.SLEEP_SCORE;

        if ("Interruptions average by swim season".equals(selected)) {
            drawSwimSeasonGraph(g, width, height);
            return;
        }

        if ("Duration average by day of week".equals(selected)) {
            drawDurationByDayGraph(g, width, height);
            return;
        }

        if ("Sleep hours".equals(selected)) {
            field = DailyRecord.SLEEP_HOURS;
        } else if ("Awake minutes".equals(selected)) {
            field = DailyRecord.AWAKE_MINUTES;
        } else if ("Interruptions".equals(selected)) {
            field = DailyRecord.INTERRUPTIONS;
        } else if ("Steps".equals(selected)) {
            field = DailyRecord.STEPS;
        } else if ("Screen time".equals(selected)) {
            field = DailyRecord.SCREEN_HOURS;
        } else if ("Exercise hours".equals(selected)) {
            field = DailyRecord.EXERCISE_HOURS;
        }

        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;

        for (DailyRecord r : records) {
            double value = r.get(field);

            if (!Double.isNaN(value)) {
                min = Math.min(min, value);
                max = Math.max(max, value);
            }
        }

        g.setColor(Color.BLACK);
        g.setFont(new Font("Arial", Font.BOLD, 16));
        g.drawString(selected + " by Date", 30, 25);

        if (min == Double.MAX_VALUE) {
            g.drawString("No data available.", 30, 60);
            return;
        }

        if (min == max) {
            min--;
            max++;
        }

        int left = 65;
        int right = width - 30;
        int top = 55;
        int bottom = height - 55;

        g.setFont(new Font("Arial", Font.PLAIN, 11));

        for (int i = 0; i <= 5; i++) {
            int y = bottom - i * (bottom - top) / 5;
            double value = min + i * (max - min) / 5;

            g.setColor(Color.LIGHT_GRAY);
            g.drawLine(left, y, right, y);

            g.setColor(Color.BLACK);
            g.drawString(String.format("%.1f", value), 10, y + 4);
        }

        g.setColor(Color.BLACK);
        g.drawLine(left, top, left, bottom);
        g.drawLine(left, bottom, right, bottom);

        int previousX = -1;
        int previousY = -1;

        for (int i = 0; i < records.size(); i++) {
            double value = records.get(i).get(field);

            if (Double.isNaN(value)) {
                previousX = -1;
                previousY = -1;
                continue;
            }

            int x = records.size() == 1
                    ? (left + right) / 2
                    : left + i * (right - left) / (records.size() - 1);

            int y = bottom - (int) ((value - min) / (max - min) * (bottom - top));

            g.setColor(Color.BLUE);
            g.fillOval(x - 4, y - 4, 8, 8);

            if (previousX != -1) {
                g.drawLine(previousX, previousY, x, y);
            }

            previousX = x;
            previousY = y;
        }

        g.setColor(Color.BLACK);
        g.drawString("Date (in recorded order)", left, height - 15);
    }

    private void drawDurationByDayGraph(Graphics2D g, int width, int height) {
        String[] days = {
            "Monday", "Tuesday", "Wednesday", "Thursday",
            "Friday", "Saturday", "Sunday"
        };

        double[] totals = new double[7];
        int[] counts = new int[7];

        for (DailyRecord r : records) {
            double value = r.get(DailyRecord.EXERCISE_HOURS);

            if (Double.isNaN(value)) {
                continue;
            }

            for (int i = 0; i < days.length; i++) {
                if (days[i].equalsIgnoreCase(r.getDayOfWeek())) {
                    totals[i] += value;
                    counts[i]++;
                    break;
                }
            }
        }

        double[] averages = new double[7];

        for (int i = 0; i < 7; i++) {
            averages[i] = counts[i] == 0
                    ? Double.NaN : totals[i] / counts[i];
        }

        drawBarGraph(g, width, height,
                "Average Exercise Duration by Day",
                days, averages, counts);
    }
    
    private void drawSwimSeasonGraph(Graphics2D g, int width, int height) {
        double[] totals = new double[2];
        int[] counts = new int[2];

        for (DailyRecord r : records) {
            double value = r.get(DailyRecord.INTERRUPTIONS);

            if (!Double.isNaN(value)) {
                int season = r.isSwimSeason() ? 1 : 0;
                totals[season] += value;
                counts[season]++;
            }
        }

        String[] labels = {"Non-swim season", "Swim season"};
        double[] averages = new double[2];

        for (int i = 0; i < 2; i++) {
            averages[i] = counts[i] == 0
                    ? Double.NaN : totals[i] / counts[i];
        }

        drawBarGraph(g, width, height,
                "Average Interruptions by Swim Season",
                labels, averages, counts);
    }
    
    private void drawBarGraph(Graphics2D g, int width, int height, String title, String[] labels, double[] averages, int[] counts) {

        g.setColor(Color.BLACK);
        g.setFont(new Font("Arial", Font.BOLD, 16));
        g.drawString(title, 30, 25);

        double max = 0;

        for (double average : averages) {
            if (!Double.isNaN(average)) {
                max = Math.max(max, average);
            }
        }

        if (max == 0) {
            g.drawString("No data available.", 30, 60);
            return;
        }

        max *= 1.15;

        int left = 65;
        int right = width - 30;
        int top = 55;
        int bottom = height - 75;

        g.setFont(new Font("Arial", Font.PLAIN, 11));

        for (int i = 0; i <= 5; i++) {
            int y = bottom - i * (bottom - top) / 5;
            double value = i * max / 5;

            g.setColor(Color.LIGHT_GRAY);
            g.drawLine(left, y, right, y);

            g.setColor(Color.BLACK);
            g.drawString(String.format("%.2f", value), 10, y + 4);
        }

        g.drawLine(left, top, left, bottom);
        g.drawLine(left, bottom, right, bottom);

        int slotWidth = (right - left) / labels.length;
        int barWidth = Math.min(70, slotWidth / 2);

        for (int i = 0; i < labels.length; i++) {
            if (Double.isNaN(averages[i])) {
                continue;
            }

            int barHeight = (int) (averages[i] / max * (bottom - top));
            int x = left + i * slotWidth + (slotWidth - barWidth) / 2;
            int y = bottom - barHeight;

            g.setColor(Color.BLUE);
            g.fillRect(x, y, barWidth, barHeight);

            g.setColor(Color.BLACK);
            g.drawString(String.format("%.2f", averages[i]),
                    x, y - 5);

            String label = labels[i];
            int labelWidth = g.getFontMetrics().stringWidth(label);

            g.drawString(label,
                    x + barWidth / 2 - labelWidth / 2,
                    bottom + 20);
        }
    }
}