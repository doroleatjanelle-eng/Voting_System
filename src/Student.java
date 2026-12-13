public class Student extends Person {
    private final String id;
    private final String password;
    private final int year;
    private final String block;
    private final String program;
    private VotingStatus status;

    Student(String id, String name, String password, int year, String block, String program, VotingStatus status) {
        super(name); 
        this.id = id;
        this.password = password;
        this.year = year;
        this.block = block;
        this.program = program;
        this.status = status;
    }

    String getId() {
        return id;
    }

    String getPassword() {
        return password;
    }

    int getYear() {
        return year;
    }

    String getBlock() {
        return block;
    }

    String getProgram() {
        return program;
    }

    VotingStatus getStatus() {
        return status;
    }

    boolean hasVoted() {
        return status == VotingStatus.VOTED;
    }

    boolean hasAbstained() {
        return status == VotingStatus.ABSTAINED;
    }

    boolean canVote() {
        return status == VotingStatus.NOT_VOTED;
    }

    void markAsVoted() {
        checkNotYetDone();
        status = VotingStatus.VOTED;
    }

    void markAsAbstained() {
        checkNotYetDone();
        status = VotingStatus.ABSTAINED;
    }

    void resetStatus() {
        status = VotingStatus.NOT_VOTED;
    }

    private void checkNotYetDone() {
        if (!canVote()) {
            throw new IllegalStateException("You have already taken part in this election.");
        }
    }

    @Override
    String getRole() {
        return "Student";
    }

    @Override
    boolean authenticate(String typedPassword) {
        return password.equals(typedPassword);
    }

    @Override
    String getDescription() {
        return "Year " + year + " Block " + block + " " + program;
    }
}
