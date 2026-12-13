public class VotingScreen extends Screen {
    public VotingScreen(Input input, Election election) {
        super(input, election);
    }
    
    @Override
    public void show() {
        if (!getElection().isOpen()) {
            System.out.println("Voting is closed.");
            return;
        }

        Student student = getElection().findStudent(getInput().ask("Enter your student number"));
        if (student == null) {
            System.out.println("No student record found.");
            return;
        }
        if (student.hasVoted()) {
            System.out.println("You have already voted.");
            return;
        }

        System.out.println();
        System.out.println("Are you trying to log in to the Voting System?");
        System.out.println("Name: " + student.getName());
        System.out.println("Email: " + student.getHiddenEmail());
        System.out.println("1. Yes, it's me");
        System.out.println("2. No, don't allow");
        if (getInput().askNumber("Enter your choice", 1, 2) == 2) {
            System.out.println("Login not allowed.");
            return;
        }
        System.out.println("Welcome, " + student.getName() + "!");
        System.out.println(student.getDescription());

        Position[] positions = getElection().getPositions();
        Candidate[] choices = new Candidate[positions.length];
        int answer = 2;
        while (answer == 2) { 
            for (int i = 0; i < positions.length; i++) {
                choices[i] = chooseCandidate(positions[i]);
            }
            System.out.println();
            System.out.println("YOUR CHOICES");
            showChoices(choices);
            System.out.println("1. Submit vote");
            System.out.println("2. Change choices");
            System.out.println("3. Cancel");
            answer = getInput().askNumber("Enter your choice", 1, 3);
        }
        if (answer == 3) {
            System.out.println("Cancelled. Your vote was not submitted.");
            return;
        }


        student.markAsVoted();
        for (Candidate candidate : choices) {
            candidate.addVote();
        }

        System.out.println();
        System.out.println("Your vote is counted. You voted for:");
        showChoices(choices);
    }

    private Candidate chooseCandidate(Position position) {
        Candidate[] candidates = position.getCandidates();
        System.out.println();
        System.out.println("Vote for " + position.getTitle());
        for (int i = 0; i < candidates.length; i++) {
            System.out.println((i + 1) + ". " + candidates[i].getName());
        }
        int number = getInput().askNumber("Enter your choice", 1, candidates.length);
        return candidates[number - 1]; 
    }

    private void showChoices(Candidate[] choices) {
        for (Candidate candidate : choices) {
            System.out.println(candidate.getName() + " - " + candidate.getDescription());
        }
    }


}
