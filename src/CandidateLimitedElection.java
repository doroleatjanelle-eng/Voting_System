import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class CandidateLimitedElection extends Election {
    private final Path dataFolder;

    CandidateLimitedElection(Path folder) throws IOException {
        super(folder);
        dataFolder = folder;
        validateStoredCandidates();
    }

    @Override
    synchronized void saveSetup(String newTitle, String newStart, String newEnd, List<Position> newPositions) {
        validateCandidates(newPositions);
        super.saveSetup(newTitle, newStart, newEnd, newPositions);
    }

    private void validateCandidates(List<Position> positions) {
        Set<String> names = new HashSet<>();
        for (Position position : positions) {
            for (Candidate candidate : position.getCandidates()) {
                String name = candidate.getName().toLowerCase(Locale.ROOT);
                if (!names.add(name)) {
                    throw duplicateCandidate(candidate.getName());
                }
            }
        }
    }

    private void validateStoredCandidates() throws IOException {
        Set<String> names = new HashSet<>();
        for (String[] row : Csv.read(dataFolder.resolve("candidates.csv"), "candidate_id,position_id,name,votes")) {
            String name = row[2].trim().toLowerCase(Locale.ROOT);
            if (!names.add(name)) {
                throw duplicateCandidate(row[2]);
            }
        }
    }

    private IllegalArgumentException duplicateCandidate(String name) {
        return new IllegalArgumentException("A candidate can run for only one position: " + name);
    }

    public static void main(String[] args) throws IOException {
        Path demoData = Files.createTempDirectory("candidate-position-rule");
        for (String file : new String[]{"students", "admins", "election", "positions", "candidates"}) {
            Files.copy(Path.of("data", file + ".csv"), demoData.resolve(file + ".csv"));
        }

        CandidateLimitedElection election = new CandidateLimitedElection(demoData);
        Position firstPosition = positionWithCandidate(1, "President", 1, "Jordan Lee");
        election.saveSetup(election.getTitle(), "2030-01-01T08:00", "2030-01-01T17:00", List.of(firstPosition));
        System.out.println("Candidate may run for one position: accepted.");

        Position secondPosition = positionWithCandidate(2, "Secretary", 2, "jordan lee");
        try {
            election.saveSetup(election.getTitle(), "2030-01-01T08:00", "2030-01-01T17:00",
                    List.of(firstPosition, secondPosition));
            throw new IllegalStateException("The duplicate candidacy should have been refused.");
        } catch (IllegalArgumentException expected) {
            System.out.println("Candidate in two positions: refused: " + expected.getMessage());
        }
    }

    private static Position positionWithCandidate(int positionId, String title, int candidateId, String name) {
        Position position = new GeneralPosition(positionId, title);
        position.addCandidate(new Candidate(candidateId, name, title, 0));
        return position;
    }
}
