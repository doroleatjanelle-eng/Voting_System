import java.util.ArrayList;
import java.util.List;

public abstract class Position {
    private final int id;
    private final String title;
    private final List<Candidate> candidates = new ArrayList<>();

    Position(int id, String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Position title cannot be empty.");
        }
        this.id = id;
        this.title = title.trim();
    }

    int getId() {
        return id;
    }

    String getTitle() {
        return title;
    }

   
    abstract int getMaxChoices();

    abstract boolean isOpenTo(Student student);

    String getProgram() {
        return null;
    }

    List<Candidate> getCandidates() {
        return candidates;
    }

    void addCandidate(Candidate newCandidate) {
        for (Candidate candidate : candidates) {
            if (candidate.getName().equalsIgnoreCase(newCandidate.getName())) {
                throw new IllegalArgumentException("Candidates must be different people.");
            }
        }
        candidates.add(newCandidate);
    }

    Candidate findCandidate(int candidateId) {
        for (Candidate candidate : candidates) {
            if (candidate.getId() == candidateId) {
                return candidate;
            }
        }
        return null;
    }

    int getTotalVotes() {
        int total = 0;
        for (Candidate candidate : candidates) {
            total = total + candidate.getVotes();
        }
        return total;
    }

    int getHighestVotes() {
        int highest = 0;
        for (Candidate candidate : candidates) {
            if (candidate.getVotes() > highest) {
                highest = candidate.getVotes();
            }
        }
        return highest;
    }
}
