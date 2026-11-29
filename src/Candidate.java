public class Candidate extends Person {
    private String position;
    private int votes = 0;

    public Candidate(String name, String position) {
        super(name);
        if (position == null || position.trim().isEmpty()) {
            throw new IllegalArgumentException("Position cannot be empty.");
        }
        this.position = position;
    }

    public int getVotes() {
        return votes;
    }

    public void addVote() {
        votes++;
    }

    @Override
    public String getDescription() {
        return "Candidate for " + position;
    }
}

