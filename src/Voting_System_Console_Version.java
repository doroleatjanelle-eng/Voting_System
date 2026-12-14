import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Voting_System_Console_Version {

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            Election election;
            try {
                election = new Election(Path.of("data"));
            } catch (IOException e) {
                System.out.println("Cannot start the voting system: " + e.getMessage());
                return;
            }

            boolean running = true;
            while (running) {
                showMenu(election);
                String choice = input.nextLine().trim();
                switch (choice) {
                    case "1":
                        studentFlow(input, election);
                        break;
                    case "2":
                        showResults(election);
                        break;
                    case "3":
                        adminFlow(input, election);
                        break;
                    case "0":
                        running = false;
                        System.out.println("Goodbye.");
                        break;
                    default:
                        System.out.println("Enter 1, 2, 3, or 0.");
                }
                if (running) {
                    System.out.println();
                }
            }
        }
    }

    private static void showMenu(Election election) {
        System.out.println("SUPREME STUDENT COUNCIL ELECTION 2026");
        System.out.println("Status: " + election.getStatus());
        System.out.println("1. Log in and vote");
        System.out.println("2. View results");
        System.out.println("3. Admin: open or close voting");
        System.out.println("0. Exit");
        System.out.print("Enter your choice: ");
    }

    private static void studentFlow(Scanner input, Election election) {
        System.out.print("Student number: ");
        String studentNumber = input.nextLine().trim();
        System.out.print("Password: ");
        String password = input.nextLine();

        Student student = election.login(studentNumber, password);
        if (student == null) {
            System.out.println("Sign-in failed. Check your student number and password.");
            return;
        }
        System.out.println("Welcome, " + student.getName() + ".");

        if (!election.isOpen()) {
            System.out.println("Voting is not open.");
            return;
        }
        if (!student.canVote()) {
            System.out.println("You have already taken part in this election.");
            return;
        }

        while (true) {
            System.out.println("V. Vote");
            System.out.println("A. Abstain");
            System.out.println("0. Return to menu");
            System.out.print("Choose an action: ");
            String action = input.nextLine().trim();
            if (action.equalsIgnoreCase("0")) {
                return;
            }
            if (action.equalsIgnoreCase("A")) {
                try {
                    election.abstain(student);
                    System.out.println("Your participation has been recorded as abstained.");
                } catch (IllegalArgumentException | IllegalStateException e) {
                    System.out.println("Could not abstain: " + e.getMessage());
                }
                return;
            }
            if (action.equalsIgnoreCase("V")) {
                castBallot(input, election, student);
                return;
            }
            System.out.println("Enter V, A, or 0.");
        }
    }

    private static void castBallot(Scanner input, Election election, Student student) {
        List<Position> positions = election.positionsFor(student);
        while (true) {
            List<Integer> choices = new ArrayList<>();
            for (Position position : positions) {
                choices.addAll(chooseCandidates(input, position));
            }

            if (choices.isEmpty()) {
                System.out.println("No candidates selected. Choose a candidate or return and abstain.");
                System.out.print("Enter R to re-enter the ballot, or 0 to return to the menu: ");
                if (!input.nextLine().trim().equalsIgnoreCase("R")) {
                    return;
                }
                continue;
            }

            showSelections(positions, choices);
            System.out.print("Submit this ballot? (Y/N): ");
            if (!input.nextLine().trim().equalsIgnoreCase("Y")) {
                continue;
            }

            try {
                election.vote(student, choices);
                System.out.println("Your ballot has been recorded. Thank you for voting.");
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Ballot was not accepted: " + e.getMessage());
            }
            return;
        }
    }

    private static List<Integer> chooseCandidates(Scanner input, Position position) {
        while (true) {
            System.out.println();
            System.out.println(position.getTitle() + " (choose up to " + position.getMaxChoices() + ")");
            for (Candidate candidate : position.getCandidates()) {
                System.out.println("  " + candidate.getId() + ". " + candidate.getName());
            }
            System.out.print("Enter candidate ID(s) separated by commas, or press Enter to leave blank: ");
            String line = input.nextLine().trim();
            List<Integer> selected = new ArrayList<>();
            if (line.isEmpty()) {
                return selected;
            }

            String[] tokens = line.split(",", -1);
            if (tokens.length > position.getMaxChoices()) {
                System.out.println("This position allows at most " + position.getMaxChoices() + " choice(s).");
                continue;
            }

            boolean valid = true;
            for (String token : tokens) {
                try {
                    int candidateId = Integer.parseInt(token.trim());
                    if (position.findCandidate(candidateId) == null) {
                        System.out.println("Candidate " + candidateId + " is not listed for this position.");
                        valid = false;
                        break;
                    }
                    if (selected.contains(candidateId)) {
                        System.out.println("Choose each candidate only once.");
                        valid = false;
                        break;
                    }
                    selected.add(candidateId);
                } catch (NumberFormatException e) {
                    System.out.println("Enter candidate IDs as numbers, separated by commas.");
                    valid = false;
                    break;
                }
            }
            if (valid) {
                return selected;
            }
        }
    }

    private static void showSelections(List<Position> positions, List<Integer> choices) {
        System.out.println();
        System.out.println("Ballot review:");
        for (Position position : positions) {
            List<String> names = new ArrayList<>();
            for (Integer id : choices) {
                Candidate candidate = position.findCandidate(id);
                if (candidate != null) {
                    names.add(candidate.getName());
                }
            }
            System.out.println("  " + position.getTitle() + ": "
                    + (names.isEmpty() ? "Left blank" : String.join(", ", names)));
        }
    }

    private static void adminFlow(Scanner input, Election election) {
        System.out.print("Administrator PIN: ");
        if (!election.checkAdminPin(input.nextLine().trim())) {
            System.out.println("Incorrect PIN. Access denied.");
            return;
        }

        try {
            if (Election.SETUP.equals(election.getStatus())) {
                System.out.print("Open voting now? (Y/N): ");
                if (input.nextLine().trim().equalsIgnoreCase("Y")) {
                    election.open();
                    System.out.println("Voting is now open.");
                }
            } else if (Election.OPEN.equals(election.getStatus())) {
                System.out.print("Close voting now? (Y/N): ");
                if (input.nextLine().trim().equalsIgnoreCase("Y")) {
                    election.close();
                    System.out.println("Voting is now closed. Results are available.");
                }
            } else {
                System.out.println("Voting is already closed. Use the administrator page to prepare another election.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("Could not change voting status: " + e.getMessage());
        }
    }

    private static void showResults(Election election) {
        Map<?, ?> results = election.results();
        if (!Boolean.TRUE.equals(results.get("available"))) {
            System.out.println("Results are available after voting closes. Current status: " + results.get("status"));
            return;
        }

        System.out.println("\nFINAL ELECTION RESULTS");
        System.out.println("Participation: " + results.get("participated") + " / " + results.get("eligible")
                + " (" + results.get("turnout") + "% turnout)");
        System.out.println("Voted: " + results.get("voted") + " | Abstained: " + results.get("abstained")
                + " | Not yet participated: " + results.get("notVoted"));
        System.out.println(Boolean.TRUE.equals(results.get("recognized"))
                ? "Election recognized (50% participation threshold reached)."
                : "Election not recognized (50% participation threshold not reached).");

        for (Object positionObject : (List<?>) results.get("positions")) {
            Map<?, ?> position = (Map<?, ?>) positionObject;
            System.out.println("\n" + position.get("title"));
            for (Object candidateObject : (List<?>) position.get("candidates")) {
                Map<?, ?> candidate = (Map<?, ?>) candidateObject;
                String mark = candidate.get("mark").toString();
                System.out.println("  " + candidate.get("name") + " - " + candidate.get("votes") + " votes"
                        + (mark.isEmpty() ? "" : " - " + mark));
            }
        }
        System.out.println();
        printGroups("Turnout by year and block", (List<?>) results.get("byYearBlock"));
        printGroups("Turnout by program", (List<?>) results.get("byProgram"));
    }

    private static void printGroups(String heading, List<?> groups) {
        System.out.println("\n" + heading + ":");
        for (Object groupObject : groups) {
            Map<?, ?> group = (Map<?, ?>) groupObject;
            System.out.println("  " + group.get("label") + ": " + group.get("voted") + " / " + group.get("total")
                    + " voted, " + group.get("abstained") + " abstained");
        }
    }
}
