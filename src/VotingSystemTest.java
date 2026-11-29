public class VotingSystemTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testPerson();
        testStudent();
        testCandidate();
        testPosition();
        testElection();

        System.out.println();
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        if (failed == 0) {
            System.out.println("ALL TESTS PASSED");
        } else {
            System.out.println("SOME TESTS FAILED");
        }
    }

    // Prints PASS if the condition is true, FAIL if it is false
    private static void check(String testName, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS: " + testName);
        } else {
            failed++;
            System.out.println("FAIL: " + testName);
        }
    }

    // Passes only if the code refuses the bad input by throwing an error
    private static void checkRejected(String testName, Runnable code) {
        try {
            code.run();
            check(testName, false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            check(testName, true);
        }
    }

    // Makes a valid student for testing
    private static Student sampleStudent() {
        return new Student("2026-00001", "Test Student", "test@example.com", 2, "A");
    }

    // Person is abstract, so we test it using a Candidate
    private static void testPerson() {
        System.out.println();
        System.out.println("--- Person ---");
        Person person = new Candidate("  Ana Cruz  ", "President");
        check("Name has extra spaces removed", person.getName().equals("Ana Cruz"));
        checkRejected("Null name is rejected", () -> new Candidate(null, "President"));
        checkRejected("Blank name is rejected", () -> new Candidate("   ", "President"));
    }

    private static void testStudent() {
        System.out.println();
        System.out.println("--- Student ---");
        Student student = sampleStudent();
        check("Student number is saved", student.getStudentNumber().equals("2026-00001"));
        check("Year and block are saved",
                student.getYear() == 2 && student.getBlock().equals("A"));
        check("Email is hidden", student.getHiddenEmail().equals("t***@example.com"));
        check("Description is correct", student.getDescription().equals("Year 2 Block A BSIT"));
        check("New student has not voted", !student.hasVoted());
        student.markAsVoted();
        check("Student is marked as voted", student.hasVoted());
        checkRejected("Voting twice is rejected", () -> student.markAsVoted());

        checkRejected("Null student number is rejected",
                () -> new Student(null, "Test", "test@example.com", 1, "A"));
        checkRejected("Blank student number is rejected",
                () -> new Student("  ", "Test", "test@example.com", 1, "A"));
        checkRejected("Null email is rejected",
                () -> new Student("1", "Test", null, 1, "A"));
        checkRejected("Email without @ is rejected",
                () -> new Student("1", "Test", "test.example.com", 1, "A"));
        checkRejected("Email starting with @ is rejected",
                () -> new Student("1", "Test", "@example.com", 1, "A"));
        checkRejected("Year 0 is rejected",
                () -> new Student("1", "Test", "test@example.com", 0, "A"));
        checkRejected("Year 5 is rejected",
                () -> new Student("1", "Test", "test@example.com", 5, "A"));
        checkRejected("Block C is rejected",
                () -> new Student("1", "Test", "test@example.com", 1, "C"));
        checkRejected("Null block is rejected",
                () -> new Student("1", "Test", "test@example.com", 1, null));
    }

    private static void testCandidate() {
        System.out.println();
        System.out.println("--- Candidate ---");
        Candidate candidate = new Candidate("Ana Cruz", "Secretary");
        check("New candidate has 0 votes", candidate.getVotes() == 0);
        candidate.addVote();
        candidate.addVote();
        check("Two votes are counted", candidate.getVotes() == 2);
        check("Description is correct",
                candidate.getDescription().equals("Candidate for Secretary"));
        checkRejected("Null position is rejected", () -> new Candidate("Ana", null));
        checkRejected("Blank position is rejected", () -> new Candidate("Ana", "  "));
    }

    private static void testPosition() {
        System.out.println();
        System.out.println("--- Position ---");
        Position position = new Position("Auditor", "A", "B", "C");
        check("Title is saved", position.getTitle().equals("Auditor"));
        check("There are 3 candidates", position.getCandidates().length == 3);
        check("Total votes starts at 0", position.getTotalVotes() == 0);

        Candidate[] candidates = position.getCandidates();
        candidates[0].addVote();
        candidates[1].addVote();
        candidates[1].addVote();
        check("Total votes is 3", position.getTotalVotes() == 3);
        check("Highest votes is 2", position.getHighestVotes() == 2);

        candidates[0] = null; // changes only the copy
        check("Original candidates are protected", position.getCandidates()[0] != null);

        checkRejected("Null title is rejected", () -> new Position(null, "A", "B", "C"));
        checkRejected("Blank title is rejected", () -> new Position(" ", "A", "B", "C"));
        checkRejected("Null candidate is rejected",
                () -> new Position("PIO", "A", null, "C"));
        checkRejected("Blank candidate is rejected",
                () -> new Position("PIO", "A", " ", "C"));
        checkRejected("Duplicate candidate is rejected",
                () -> new Position("PIO", "A", "B", "A"));
    }

    private static void testElection() {
        System.out.println();
        System.out.println("--- Election ---");
        Election election = new Election();
        check("There are 800 students", election.getStudents().length == 800);
        check("There are 7 positions", election.getPositions().length == 7);
        check("Voting starts open", election.isOpen());
        election.setOpen(false);
        check("Voting can be closed", !election.isOpen());
        election.setOpen(true);
        check("Voting can be reopened", election.isOpen());

        check("Existing student is found", election.findStudent("2026-01232") != null);
        check("Unknown student number returns null", election.findStudent("abc") == null);
        check("Empty student number returns null", election.findStudent("") == null);
        check("Null student number returns null", election.findStudent(null) == null);

        Student[] students = election.getStudents();
        students[0] = null;
        check("Original students are protected", election.getStudents()[0] != null);

        Position[] positions = election.getPositions();
        positions[0] = null;
        check("Original positions are protected", election.getPositions()[0] != null);
    }
}
