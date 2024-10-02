import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AverageTimeDifferenceCalculator {

    public static void main(String[] args) {
        String filename = "time.txt"; // Replace with your file path
        try {
            double averageTimeDifference = calculateAverageTimeDifference(filename);
            System.out.println("Average time difference: " + averageTimeDifference + " seconds");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static double calculateAverageTimeDifference(String filename) throws IOException {
        List<LocalDateTime> creationTimes = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                LocalDateTime creationTime = parseCreationTime(line);
                if (creationTime != null) {
                    creationTimes.add(creationTime);
                }
            }
        }

        double totalDifference = 0;
        for (int i = 1; i < creationTimes.size(); i++) {
            LocalDateTime previousTime = creationTimes.get(i - 1);
            LocalDateTime currentTime = creationTimes.get(i);
            totalDifference += Duration.between(previousTime, currentTime).getSeconds();
        }

        // Calculate average time difference
        return totalDifference / (creationTimes.size() - 1);
    }

    public static LocalDateTime parseCreationTime(String line) {
        try {
            int startIndex = line.indexOf("Creation time: ") + "Creation time: ".length();
            String timeString = line.substring(startIndex);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
            return LocalDateTime.parse(timeString, formatter);
        } catch (Exception e) {
            return null;
        }
    }
}
