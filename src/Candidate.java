public class Candidate extends Person {
    private final int id;
    private final String position;
    private int votes;

    Candidate(int id, String name, String position, int votes) {
        super(name);
        this.id = id;
        this.position = position;
        this.votes = votes;
    }

    int getId() {
        return id;
    }

    int getVotes() {
        return votes;
    }

    void addVote() {
        votes++;
    }

    void clearVotes() {
        votes = 0;
    }

    @Override
    String getRole() {
        return "Candidate";
    }

    @Override
    String getDescription() {
        return "Candidate for " + position;
    }
}
