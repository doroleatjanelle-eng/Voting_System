public class Position {
    private String title;
    private Candidate[] candidates = new Candidate[3];

    public Position(String title, String name1, String name2, String name3) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Position title cannot be empty.");
        }
        if (name1 == null || name2 == null || name3 == null) {
            throw new IllegalArgumentException("Candidate names cannot be empty.");
        }
        if (name1.equals(name2) || name1.equals(name3) || name2.equals(name3)) {
            throw new IllegalArgumentException("Candidates must be different people.");
        }
        this.title = title;
        candidates[0] = new Candidate(name1, title);
        candidates[1] = new Candidate(name2, title);
        candidates[2] = new Candidate(name3, title);
    }

    public String getTitle() {
        return title;
    }

    public Candidate[] getCandidates() {
        return candidates.clone();
    }

    public int getTotalVotes() {
        int total = 0;
        for (Candidate candidate : candidates) {
            total = total + candidate.getVotes();
        }
        return total;
    }

    public int getHighestVotes() {
        int highest = 0;
        for (Candidate candidate : candidates) {
            if (candidate.getVotes() > highest) {
                highest = candidate.getVotes();
            }
        }
        return highest;
    }
}
