public class ResultsScreen extends Screen {
    public ResultsScreen(Input input, Election election) {
        super(input, election);
    }

    @Override
    public void show() {
        if (getElection().isOpen()) {
            System.out.println("Results are not available yet. Voting is still open.");
            return;
        }

        int registered = getElection().getStudents().length;
        int voters = 0;
        for (Student student : getElection().getStudents()) {
            if (student.hasVoted()) {
                voters++;
            }
        }
        boolean passed = voters * 2 >= registered; 

        System.out.println();
        System.out.println("ELECTION RESULTS");
        System.out.println("Voters: " + voters + " of " + registered);
        System.out.println("Turnout: " + percent(voters, registered) + "%");
        if (passed) {
            System.out.println("50% turnout reached.");
        } else {
            System.out.println("50% turnout not reached. No winners are recognized.");
        }

        for (Position position : getElection().getPositions()) {
            showPosition(position, passed);
        }

        System.out.println();
        System.out.println("TURNOUT BY YEAR AND BLOCK");
        for (int year = 1; year <= 4; year++) {
            showTurnout(year, "A");
            showTurnout(year, "B");
            showYearTotal(year);
        }
    }

    private void showPosition(Position position, boolean passed) {
        int highest = position.getHighestVotes();

        // Count how many candidates have the highest votes, to check for a tie
        int leaders = 0;
        for (Candidate candidate : position.getCandidates()) {
            if (candidate.getVotes() == highest) {
                leaders++;
            }
        }

        System.out.println();
        System.out.println(position.getTitle());
        for (Candidate candidate : position.getCandidates()) {
            String mark = "";
            if (passed && candidate.getVotes() == highest) {
                if (leaders == 1) {
                    mark = " (WINNER)";
                } else {
                    mark = " (TIE)";
                }
            }
            System.out.println(candidate.getName() + ": " + candidate.getVotes() + " vote(s), "
                    + percent(candidate.getVotes(), position.getTotalVotes()) + "%" + mark);
        }
    }

    private void showTurnout(int year, String block) {
        int voted = 0;
        int total = 0;
        for (Student student : getElection().getStudents()) {
            if (student.getYear() == year && student.getBlock().equals(block)) {
                total++;
                if (student.hasVoted()) {
                    voted++;
                }
            }
        }
        System.out.println("Year " + year + " Block " + block + ": " + voted + " of " + total
                + " (" + percent(voted, total) + "%)");
    }

    private void showYearTotal(int year) {
        int voted = 0;
        int total = 0;
        for (Student student : getElection().getStudents()) {
            if (student.getYear() == year) {
                total++;
                if (student.hasVoted()) {
                    voted++;
                }
            }
        }
        System.out.println("Year " + year + " Total: " + voted + " of " + total
                + " (" + percent(voted, total) + "%)");
    }
}
