import java.util.Scanner;

public class VOTING_SYSTEM_MAIN {
    public static void main(String[] args) {
        Input input = new Input();
        Election election = new Election();

        Screen voting = new VotingScreen(input, election);
        Screen results = new ResultsScreen(input, election);
        Screen admin = new AdminScreen(input, election);

        int choice = -1;
        while (choice != 0) {
            System.out.println();
            System.out.println("STUDENT COUNCIL ELECTION 2026");
            System.out.println("1. Log in and vote");
            System.out.println("2. View results");
            System.out.println("3. Admin: open or close voting");
            System.out.println("0. Exit");
            choice = input.askNumber("Enter your choice", 0, 3);

            if (choice == 1) {
                voting.show();
            } else if (choice == 2) {
                results.show();
            } else if (choice == 3) {
                admin.show();
            }
        }
        System.out.println("Goodbye!");
    }
}


// Reads what the user types
class Input {
    private Scanner scanner;

    public Input() {
        scanner = new Scanner(System.in);
    }

    public String ask(String question) {
        System.out.println(question + ":");
        return scanner.nextLine().trim();
    }

    // Asks again until the number is between min and max
    public int askNumber(String question, int min, int max) {
        while (true) {
            String typed = ask(question);
            for (int number = min; number <= max; number++) {
                if (typed.equals("" + number)) {
                    return number;
                }
            }
            System.out.println("Please type a number from " + min + " to " + max + ".");
        }
    }
}

// Parent class
abstract class Person {
    private String name;

    public Person(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }
        this.name = name.trim();
    }

    public String getName() {
        return name;
    }

    // Each subclass must write its own version
    public abstract String getDescription();
}

// Student is a subclass of Person
class Student extends Person {
    private String studentNumber;
    private String email;
    private int year;
    private String block;
    private boolean voted = false; // remembers IF the student voted, not WHO was chosen

    public Student(String studentNumber, String name, String email, int year, String block) {
        super(name); // sends the name to the Person class
        if (studentNumber == null || studentNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Student number cannot be empty.");
        }
        if (email == null || email.indexOf("@") < 1) {
            throw new IllegalArgumentException("Email is not valid.");
        }
        if (year < 1 || year > 4) {
            throw new IllegalArgumentException("Year must be from 1 to 4.");
        }
        if (block == null || !(block.equals("A") || block.equals("B"))) {
            throw new IllegalArgumentException("Block must be A or B.");
        }
        this.studentNumber = studentNumber;
        this.email = email;
        this.year = year;
        this.block = block;
    }

    public String getStudentNumber() {
        return studentNumber;
    }

    // Hides most of the email, example: a***@gmail.com
    public String getHiddenEmail() {
        return email.charAt(0) + "***" + email.substring(email.indexOf("@"));
    }

    public int getYear() {
        return year;
    }

    public String getBlock() {
        return block;
    }

    public boolean hasVoted() {
        return voted;
    }

    public void markAsVoted() {
        if (voted) {
            throw new IllegalStateException("This student has already voted.");
        }
        voted = true;
    }

    @Override
    public String getDescription() {
        return "Year " + year + " Block " + block + " BSIT";
    }
}

// Candidate is a subclass of Person
class Candidate extends Person {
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

// One position and its 3 candidates
class Position {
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

    // Returns a copy of the array, so outside code cannot replace candidates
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

// Keeps the students, the positions, and the open/closed status
class Election {
    private Student[] students = new Student[800];
    private Position[] positions = new Position[7];
    private boolean open = true;

    public Election() {
        positions[0] = new Position("President", "Sofia Reyes", "Jasmine De la Cruz", "Solane Dimagiba");
        positions[1] = new Position("Vice President", "Sharlyn Reyes", "Leo De la Cruz", "Glaiza Dimagiba");
        positions[2] = new Position("Secretary", "Janelle Wang", "Miguel Santos", "Andrea Cruz");
        positions[3] = new Position("Treasurer", "Mark Reyes", "John De la Cruz", "Liza Dimagiba");
        positions[4] = new Position("Auditor", "Hazel Reyes", "Ryan De la Cruz", "Kim Dimagiba");
        positions[5] = new Position("PIO", "Bea Reyes", "Paolo De la Cruz", "Rica Dimagiba");
        positions[6] = new Position("Business Manager", "Carlo Reyes", "Ken De la Cruz", "Joy Dimagiba");
        addSampleStudents();
    }

    // Creates 800 sample students: 200 per year, 100 per block
    private void addSampleStudents() {
        String[] firstNames = {"Maria", "Juan", "Ana", "Carlo", "Bea", "Paolo", "Kim", "Rica",
                "Mark", "Liza", "Joy", "Ken", "Dana", "Vince", "Hazel", "Ryan"};
        String[] lastNames = {"Santos", "Garcia", "Mendoza", "Bautista", "Ramos", "Torres",
                "Flores", "Aquino", "Castro", "Navarro", "Lopez", "Rivera"};

        for (int i = 0; i < students.length; i++) {
            String number = "2026-0" + (1232 + i);
            String name = firstNames[i % 16] + " " + lastNames[(i / 16) % 12];
            String email = "student" + i + "@example.com";
            int year = i / 200 + 1;

            String block = "B";
            if (i % 200 < 100) {
                block = "A";
            }

            if (number.equals("2026-01482")) {
                name = "Jessica Conda";
                email = "alexa.conda@gmail.com";
            }
            students[i] = new Student(number, name, email, year, block);
        }
    }

    public Student findStudent(String studentNumber) {
        for (Student student : students) {
            if (student.getStudentNumber().equals(studentNumber)) {
                return student;
            }
        }
        return null; // not found
    }

    // Returns a copy of the array, so outside code cannot replace students
    public Student[] getStudents() {
        return students.clone();
    }

    // Returns a copy of the array, so outside code cannot replace positions
    public Position[] getPositions() {
        return positions.clone();
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }
}

// Parent class of all screens
abstract class Screen {
    private Input input;
    private Election election;

    public Screen(Input input, Election election) {
        this.input = input;
        this.election = election;
    }

    // "protected" means only subclasses can use these getters
    protected Input getInput() {
        return input;
    }

    protected Election getElection() {
        return election;
    }

    public abstract void show();

    // Example: percent(1, 4) gives 25.0
    protected double percent(int part, int total) {
        if (total == 0) {
            return 0;
        }
        return Math.round(part * 1000.0 / total) / 10.0;
    }
}

class VotingScreen extends Screen {
    public VotingScreen(Input input, Election election) {
        super(input, election);
    }

    @Override
    public void show() {
        if (!getElection().isOpen()) {
            System.out.println("Voting is closed.");
            return;
        }

        // Step 1: log in
        Student student = getElection().findStudent(getInput().ask("Enter your student number"));
        if (student == null) {
            System.out.println("No student record found.");
            return;
        }
        if (student.hasVoted()) {
            System.out.println("You have already voted.");
            return;
        }

        // Step 2: confirm identity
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

        // Step 3 and 4: choose candidates, then review
        Position[] positions = getElection().getPositions();
        Candidate[] choices = new Candidate[positions.length];
        int answer = 2;
        while (answer == 2) { // repeats while the voter wants to change choices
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

        // Step 5: save the vote (mark the student first, so a repeat vote
        // is refused before any candidate is counted)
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
        return candidates[number - 1]; // arrays start at 0
    }

    private void showChoices(Candidate[] choices) {
        for (Candidate candidate : choices) {
            System.out.println(candidate.getName() + " - " + candidate.getDescription());
        }
    }
}

class ResultsScreen extends Screen {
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
        boolean passed = voters * 2 >= registered; // at least 50% voted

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

class AdminScreen extends Screen {
    public AdminScreen(Input input, Election election) {
        super(input, election);
    }

    @Override
    public void show() {
        if (!getInput().ask("Enter admin PIN").equals("1234")) {
            System.out.println("Wrong PIN.");
            return;
        }
        System.out.println("1. Open voting");
        System.out.println("2. Close voting");
        int choice = getInput().askNumber("Enter your choice", 1, 2);
        getElection().setOpen(choice == 1);

        if (getElection().isOpen()) {
            System.out.println("Voting is now OPEN.");
        } else {
            System.out.println("Voting is now CLOSED.");
        }
    }
}
