import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class Csv {

    static List<String[]> read(Path file, String expectedHeader) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IOException("Missing data file: " + file.getFileName() + ". Restore it to the data folder and restart.");
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IOException("Could not read " + file.getFileName() + ". Check that it is a valid UTF-8 CSV file.", e);
        }
        if (lines.isEmpty() || !lines.get(0).trim().equals(expectedHeader)) {
            throw new IOException("Invalid or missing header in " + file.getFileName() + ". Restore the original CSV header.");
        }

        List<String[]> rows = new ArrayList<>();
        int expectedColumns = expectedHeader.split(",", -1).length;
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (!line.isBlank()) {
                String[] row = line.split(",", -1);
                if (row.length != expectedColumns) {
                    throw new IOException("Damaged row " + (i + 1) + " in " + file.getFileName()
                            + ". Check that every row has " + expectedColumns + " columns.");
                }
                rows.add(row);
            }
        }
        return rows;
    }

    static void write(Path file, String header, List<String[]> rows) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(header);
        for (String[] row : rows) {
            lines.add(String.join(",", row));
        }

        Path temporary = Path.of(file + ".tmp");
        Files.write(temporary, lines, StandardCharsets.UTF_8);
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }
}
