import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class VotingSystemTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        testPeople();
        testPositions();
        testFactory();
        testSetupValidationRules();
        testElection();
        testResultsPolicies();
        testCandidatePositionRule();
        testHttpFlow();
        testCsvRecoveryMessages();

        System.out.println();
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
        System.out.println(failed == 0 ? "ALL TESTS PASSED" : "SOME TESTS FAILED");
        if (failed > 0) System.exit(1);
    }

    private static void check(String name, boolean condition) {
        if (condition) passed++; else failed++;
        System.out.println((condition ? "PASS: " : "FAIL: ") + name);
    }

    private static void checkRejected(String name, Runnable code) {
        try {
            code.run();
            check(name, false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            check(name, true);
        }
    }

    private static Student student(String program) {
        return new Student("2026-0001", "Ana Cruz", "secret", 2, "A", program, VotingStatus.NOT_VOTED);
    }

    private static void testPeople() {
        System.out.println();
        System.out.println("--- Person subclasses: same calls, different results ---");
        List<Person> people = new ArrayList<>();
        people.add(student("BSIT"));
        people.add(new Admin("A001", "Admin", "1234"));
        people.add(new Candidate(1, "Bea Reyes", "President", 0));
        String[] roles = {"Student", "Administrator", "Candidate"};
        String[] descriptions = {"Year 2 Block A BSIT", "Election administrator", "Candidate for President"};
        String[] secrets = {"secret", "1234", "anything"};
        boolean[] accepted = {true, true, false};
        for (int i = 0; i < people.size(); i++) {
            Person p = people.get(i);
            check(roles[i] + ": role", p.getRole().equals(roles[i]));
            check(roles[i] + ": description", p.getDescription().equals(descriptions[i]));
            check(roles[i] + ": summary uses role and description", p.getSummary().equals(p.getName() + " (" + roles[i] + ") - " + descriptions[i]));
            check(roles[i] + ": authenticate with its own secret is " + accepted[i], p.authenticate(secrets[i]) == accepted[i]);
            check(roles[i] + ": authenticate with a wrong secret fails", !p.authenticate("wrong"));
            check(roles[i] + ": authenticate with null fails", !p.authenticate(null));
        }
        checkRejected("Blank name is rejected by the base class", () -> new Candidate(1, "  ", "President", 0));
        Student s = student("BSIT");
        s.markAsVoted();
        check("Student is marked as voted", s.hasVoted());
        checkRejected("Student cannot vote twice", s::markAsVoted);
        Candidate c = new Candidate(2, "Leo", "Auditor", 0);
        c.addVote();
        c.addVote();
        check("Candidate counts votes", c.getVotes() == 2);
    }

    private static void testPositions() {
        System.out.println();
        System.out.println("--- Position subclasses: same calls, different results ---");
        List<Position> positions = new ArrayList<>();
        positions.add(new GeneralPosition(1, "President"));
        positions.add(new RepresentativePosition(2, "BSIT"));
        String[] names = {"General", "Representative"};
        int[] limits = {1, 2};
        boolean[] sameProgram = {true, true};
        boolean[] otherProgram = {true, false};
        String[] programs = {null, "BSIT"};
        for (int i = 0; i < positions.size(); i++) {
            Position p = positions.get(i);
            check(names[i] + ": choice limit is " + limits[i], p.getMaxChoices() == limits[i]);
            check(names[i] + ": open to a student of the same program is " + sameProgram[i], p.isOpenTo(student("BSIT")) == sameProgram[i]);
            check(names[i] + ": open to a student of another program is " + otherProgram[i], p.isOpenTo(student("BSCS")) == otherProgram[i]);
            check(names[i] + ": program value", programs[i] == null ? p.getProgram() == null : programs[i].equals(p.getProgram()));
            p.addCandidate(new Candidate(10 + i, "One " + i, p.getTitle(), 3));
            p.addCandidate(new Candidate(20 + i, "Two " + i, p.getTitle(), 1));
            check(names[i] + ": total votes", p.getTotalVotes() == 4);
            check(names[i] + ": highest votes", p.getHighestVotes() == 3);
            Position same = p;
            checkRejected(names[i] + ": duplicate candidate is rejected", () -> same.addCandidate(new Candidate(99, same.getCandidates().get(0).getName().toUpperCase(), same.getTitle(), 0)));
        }
        check("Representative title is built from the program", positions.get(1).getTitle().equals("Representative: BSIT"));
        checkRejected("Representative needs a program", () -> new RepresentativePosition(3, " "));
        checkRejected("Position needs a title", () -> new GeneralPosition(3, " "));
    }

    private static void testSetupValidationRules() throws Exception {
        System.out.println();
        System.out.println("--- Election setup rules ---");
        final String start = "2030-01-01T08:00";
        final String end = "2030-01-01T17:00";
        List<Position> validPositions = List.of(positionWithCandidate(1, "President", 1, "Alex Lee"));

        Election emptyTitle = copyElection("empty-title");
        checkRejected("Election title cannot be blank", () -> emptyTitle.saveSetup(" ", start, end, validPositions));
        Election commaTitle = copyElection("comma-title");
        checkRejected("Election title cannot contain a comma", () -> commaTitle.saveSetup("Election, 2030", start, end, validPositions));
        Election commaPosition = copyElection("comma-position");
        checkRejected("Position title cannot contain a comma", () -> commaPosition.saveSetup("Election", start, end,
                List.of(positionWithCandidate(1, "President, General", 1, "Alex Lee"))));
        Election commaCandidate = copyElection("comma-candidate");
        checkRejected("Candidate name cannot contain a comma", () -> commaCandidate.saveSetup("Election", start, end,
                List.of(positionWithCandidate(1, "President", 1, "Alex, Lee"))));
        Election badDate = copyElection("bad-date");
        checkRejected("Malformed date is rejected", () -> badDate.saveSetup("Election", "tomorrow", end, validPositions));

        Election noDates = copyElection("no-dates");
        noDates.saveSetup("Election", "", "", validPositions);
        checkRejected("Election cannot open without a voting window", noDates::open);
        Election reversedWindow = copyElection("reversed-window");
        reversedWindow.saveSetup("Election", end, start, validPositions);
        checkRejected("Election cannot open when the end precedes the start", reversedWindow::open);
        Election noPositions = copyElection("no-positions");
        noPositions.saveSetup("Election", start, end, List.of());
        checkRejected("Election cannot open without positions", noPositions::open);
        Election noCandidates = copyElection("no-candidates");
        noCandidates.saveSetup("Election", start, end, List.of(new GeneralPosition(1, "President")));
        checkRejected("Election cannot open with a position that has no candidates", noCandidates::open);

        Election representativeLimit = copyElection("representative-limit");
        Position representative = new RepresentativePosition(70, "BSIT");
        representative.addCandidate(new Candidate(701, "One", representative.getTitle(), 0));
        representative.addCandidate(new Candidate(702, "Two", representative.getTitle(), 0));
        representative.addCandidate(new Candidate(703, "Three", representative.getTitle(), 0));
        representativeLimit.saveSetup("Election", start, end, List.of(representative));
        representativeLimit.open();
        Student bsit = representativeLimit.findStudent("202601232");
        checkRejected("Representative position rejects more than two choices", () -> representativeLimit.vote(bsit,
                List.of(701, 702, 703)));
    }

    private static void testFactory() {
        System.out.println();
        System.out.println("--- Factory builds the right subclass ---");
        Position general = PositionFactory.create(1, "Treasurer");
        Position rep = PositionFactory.create(2, "Representative: BSCS");
        check("Plain title becomes a GeneralPosition", general.getClass() == GeneralPosition.class);
        check("Representative title becomes a RepresentativePosition", rep.getClass() == RepresentativePosition.class);
        check("Representative program is read from the title", "BSCS".equals(rep.getProgram()));
    }

    private static void testElection() throws Exception {
        System.out.println();
        System.out.println("--- Election uses every subclass in the main flow ---");
        // Work on a copy of the data, so testing never changes the real files.
        Path dir = Files.createTempDirectory("voting-test");
        for (String file : new String[]{"students", "admins", "election", "positions", "candidates"}) {
            Files.copy(Path.of("data", file + ".csv"), dir.resolve(file + ".csv"));
        }
        Election election = new Election(dir);
        if (election.isOpen()) {
            election.close();
        }
        if (election.getStatus().equals(Election.CLOSED)) {
            election.reset();
        }
        Student bsit = null;
        Student bscs = null;
        for (Student s : studentsOf(election)) {
            if (bsit == null && s.getProgram().equals("BSIT")) bsit = s;
            if (bscs == null && s.getProgram().equals("BSCS")) bscs = s;
        }
        final Student bsitStudent = bsit;
        check("Login works for a student (Student.authenticate)", election.login(bsit.getId(), bsit.getPassword()) == bsit);
        check("Login rejects a wrong password", election.login(bsit.getId(), "wrong") == null);
        check("Admin PIN works (Admin.authenticate)", election.checkAdminPin("1234"));
        check("Admin PIN rejects a wrong PIN", !election.checkAdminPin("0000"));

        checkRejected("Voting is rejected before the election opens", () -> election.vote(bsitStudent, List.of(1)));
        checkRejected("Abstaining is rejected before the election opens", () -> election.abstain(bsitStudent));
        checkRejected("A null student cannot vote", () -> election.vote(null, List.of(1)));
        checkRejected("A null student cannot abstain", () -> election.abstain(null));
        checkRejected("Closing is rejected before the election opens", election::close);
        checkRejected("Reset is rejected before the election closes", election::reset);

        List<Position> duplicateTitles = List.of(
                new GeneralPosition(90, "Duplicate"), new GeneralPosition(91, "duplicate"));
        checkRejected("Duplicate position titles are rejected", () -> election.saveSetup("Test", "2026-12-13T08:00",
                "2026-12-13T17:00", duplicateTitles));
        checkRejected("Malformed setup date is rejected", () -> election.saveSetup("Test", "not-a-date",
                "2026-12-13T17:00", List.of(new GeneralPosition(90, "Test position"))));

        List<Position> ballot = election.positionsFor(bsit);
        int reps = 0;
        for (Position p : ballot) if (p.getProgram() != null) reps++;
        check("A BSIT student sees exactly one representative position", reps == 1);

        election.open();
        checkRejected("Election setup is locked while voting is open", () -> election.saveSetup("Changed",
                "2030-01-01T08:00", "2030-01-01T17:00", List.of()));
        Position general = null;
        Position bsitRep = null;
        Position bscsRep = null;
        for (Position p : election.positionsFor(bsit)) {
            if (p.getProgram() == null && general == null) general = p;
            if ("BSIT".equals(p.getProgram())) bsitRep = p;
        }
        for (Position p : election.positionsFor(bscs)) if ("BSCS".equals(p.getProgram())) bscsRep = p;

        final Student other = bscs;
        final Student first = bsit;
        final int generalCandidateId = general.getCandidates().get(0).getId();
        final int bsitRepCandidateId = bsitRep.getCandidates().get(0).getId();
        final int bscsRepCandidateId = bscsRep.getCandidates().get(0).getId();
        List<Integer> wrongProgram = List.of(bsitRep.getCandidates().get(0).getId());
        checkRejected("A BSCS student cannot vote for the BSIT representative", () -> election.vote(other, wrongProgram));
        checkRejected("A ballot containing an ineligible candidate is rejected", () -> election.vote(first,
                List.of(generalCandidateId, bscsRepCandidateId)));

        List<Integer> tooMany = List.of(general.getCandidates().get(0).getId(), general.getCandidates().get(1).getId());
        checkRejected("General position limit of 1 is enforced", () -> election.vote(first, tooMany));
        checkRejected("An empty ballot is rejected", () -> election.vote(first, List.of()));
        checkRejected("A duplicate candidate selection is rejected", () -> election.vote(first,
                List.of(generalCandidateId, generalCandidateId)));
        checkRejected("A repeated representative selection is rejected as an invalid ballot", () -> election.vote(first,
                List.of(bsitRepCandidateId, bsitRepCandidateId)));
        checkRejected("An unknown candidate selection is rejected", () -> election.vote(first, List.of(999999)));
        checkRejected("A null ballot is rejected", () -> election.vote(first, null));
        checkRejected("A null candidate ID is rejected", () -> election.vote(first, java.util.Collections.singletonList(null)));

        int repBefore = bsitRep.getCandidates().get(0).getVotes();
        election.vote(bsit, List.of(bsitRep.getCandidates().get(0).getId(), bsitRep.getCandidates().get(1).getId(),
                general.getCandidates().get(0).getId()));
        check("Ballot with 2 representatives and 1 general choice is accepted", bsit.hasVoted());
        check("Representative candidate received a vote", bsitRep.getCandidates().get(0).getVotes() == repBefore + 1);
        Election reloaded = new Election(dir);
        check("Student voting status survives a program restart", reloaded.findStudent(bsit.getId()).hasVoted());
        check("Candidate vote totals survive a program restart",
                reloaded.positionsFor(bsit).get(0).getCandidates().get(0).getVotes() >= 1);
        check("Election status survives a program restart", Election.OPEN.equals(reloaded.getStatus()));
        checkRejected("A student who voted cannot abstain afterwards", () -> election.abstain(first));

        election.vote(bscs, List.of(bscsRep.getCandidates().get(0).getId()));
        check("A BSCS student can vote for the BSCS representative", bscs.hasVoted());

        Student abstainingStudent = election.findStudent("202601234");
        election.abstain(abstainingStudent);
        check("A student can abstain", abstainingStudent.hasAbstained());
        checkRejected("A student cannot abstain twice", () -> election.abstain(abstainingStudent));
        check("Stats report voted, abstained and pending participation", (int) election.stats().get("voted") == 2
                && (int) election.stats().get("abstained") == 1
                && (int) election.stats().get("notVoted") == studentsOf(election).size() - 3);
        checkRejected("A student who abstained cannot vote", () -> election.vote(abstainingStudent,
                List.of(generalCandidateId)));

        election.close();
        check("Closing changes the election status", Election.CLOSED.equals(election.getStatus()));
        checkRejected("A closed election cannot be opened again", election::open);
        checkRejected("A closed election cannot be closed twice", election::close);
        check("Results become available after closing", Boolean.TRUE.equals(election.results().get("available")));
        checkRejected("Voting is rejected after closing", () -> election.vote(election.findStudent("202601235"),
                List.of(generalCandidateId)));
        election.reset();
        check("Reset returns election to setup", Election.SETUP.equals(election.getStatus()));
        checkRejected("Reset is only allowed after an election closes", election::reset);
        check("Reset clears student participation status", election.findStudent("202601234").canVote());
        check("Reset clears candidate vote counts", general.getCandidates().get(0).getVotes() == 0);

        List<Person> roster = election.sampleRoster();
        check("Sample roster holds an admin, a student and a candidate", roster.size() == 3);
        String roles = "";
        for (Person p : roster) roles += p.getRole() + ";";
        check("Roster roles come from overridden methods", roles.equals("Administrator;Student;Candidate;"));
    }

    private static void testCandidatePositionRule() throws Exception {
        System.out.println();
        System.out.println("--- Candidate can run for only one position ---");
        Path dir = Files.createTempDirectory("candidate-position-test");
        for (String file : new String[]{"students", "admins", "election", "positions", "candidates"}) {
            Files.copy(Path.of("data", file + ".csv"), dir.resolve(file + ".csv"));
        }
        CandidateLimitedElection election = new CandidateLimitedElection(dir);
        Position president = new GeneralPosition(1, "President");
        president.addCandidate(new Candidate(1, "Jordan Lee", "President", 0));
        election.saveSetup("Test election", "2030-01-01T08:00", "2030-01-01T17:00", List.of(president));
        check("A candidate can be added to one position", election.setupView().get("status").equals(Election.SETUP));

        Position secretary = new GeneralPosition(2, "Secretary");
        secretary.addCandidate(new Candidate(2, "jordan lee", "Secretary", 0));
        checkRejected("A candidate cannot be added to a second position", () -> election.saveSetup("Test election",
                "2030-01-01T08:00", "2030-01-01T17:00", List.of(president, secretary)));

        Path duplicateStoredDir = Files.createTempDirectory("candidate-position-stored-test");
        for (String file : new String[]{"students", "admins", "election", "positions", "candidates"}) {
            Files.copy(Path.of("data", file + ".csv"), duplicateStoredDir.resolve(file + ".csv"));
        }
        String firstCandidate = Files.readAllLines(duplicateStoredDir.resolve("candidates.csv"), StandardCharsets.UTF_8).get(1);
        String duplicateName = firstCandidate.split(",", -1)[2];
        Files.writeString(duplicateStoredDir.resolve("candidates.csv"),
                "\n999,2," + duplicateName + ",0", StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
        try {
            new CandidateLimitedElection(duplicateStoredDir);
            check("Existing duplicate candidacies are rejected when loaded", false);
        } catch (IllegalArgumentException e) {
            check("Existing duplicate candidacies are rejected when loaded", e.getMessage().contains("only one position"));
        }
    }

    private static void testResultsPolicies() throws Exception {
        System.out.println();
        System.out.println("--- Results and recognition policies ---");
        Election election = smallElection();
        Student first = election.findStudent("900001");
        Student second = election.findStudent("900002");
        Student third = election.findStudent("900003");
        Position president = election.positionsFor(first).stream()
                .filter(position -> position.getTitle().equals("President")).findFirst().orElseThrow();
        List<Candidate> candidates = president.getCandidates();

        check("Results stay hidden before the election closes", Boolean.FALSE.equals(election.results().get("available")));
        election.open();
        election.vote(first, List.of(candidates.get(0).getId()));
        election.vote(second, List.of(candidates.get(1).getId()));
        election.close();

        Map<?, ?> recognizedResults = (Map<?, ?>) election.results();
        check("Exactly 50 percent participation recognizes the election",
                Boolean.TRUE.equals(recognizedResults.get("recognized")));
        List<?> resultPositions = (List<?>) recognizedResults.get("positions");
        Map<?, ?> presidentResults = findResultByTitle(resultPositions, "President");
        List<?> candidateResults = (List<?>) presidentResults.get("candidates");
        check("Equal leading candidates are marked as a tie",
                candidateResults.stream().filter(item -> "TIE".equals(((Map<?, ?>) item).get("mark"))).count() == 2);
        List<?> yearBlockResults = (List<?>) recognizedResults.get("byYearBlock");
        List<?> programResults = (List<?>) recognizedResults.get("byProgram");
        check("Results include turnout grouped by year and block", findGroup(yearBlockResults, "Year 1 / Block A") != null);
        check("Results include turnout grouped by program", findGroup(programResults, "BSIT") != null);
        check("Eligible group totals include students who did not participate",
                Integer.valueOf(2).equals(findGroup(programResults, "BSIT").get("total")));

        election.reset();
        election.open();
        election.vote(first, List.of(candidates.get(0).getId()));
        election.close();
        Map<?, ?> belowThreshold = (Map<?, ?>) election.results();
        check("Participation below 50 percent does not recognize the election",
                Boolean.FALSE.equals(belowThreshold.get("recognized")));
        List<?> belowThresholdPositions = (List<?>) belowThreshold.get("positions");
        Map<?, ?> belowThresholdPresident = findResultByTitle(belowThresholdPositions, "President");
        List<?> belowThresholdCandidates = (List<?>) belowThresholdPresident.get("candidates");
        check("No winner is marked when turnout is below the threshold",
                belowThresholdCandidates.stream().allMatch(item -> "".equals(((Map<?, ?>) item).get("mark"))));
    }

    private static void testHttpFlow() throws Exception {
        System.out.println();
        System.out.println("--- Student and admin HTTP flow ---");
        Path dir = Files.createTempDirectory("voting-http-test");
        for (String file : new String[]{"students", "admins", "election", "positions", "candidates"}) {
            Files.copy(Path.of("data", file + ".csv"), dir.resolve(file + ".csv"));
        }
        Election election = new Election(dir);
        Student student = studentsOf(election).get(0);
        HttpServer studentServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        HttpServer adminServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        studentServer.createContext("/", new Handler(election, false));
        adminServer.createContext("/", new Handler(election, true));
        studentServer.start();
        adminServer.start();
        try {
            int studentPort = studentServer.getAddress().getPort();
            int adminPort = adminServer.getAddress().getPort();
            ApiResponse response = api(studentPort, "GET", "/api/student/ballot", "", null);
            check("Student endpoints require a valid session", response.status == 401
                    && response.body.contains("Please sign in again"));

            response = api(studentPort, "POST", "/api/student/login", "%ZZ=bad", null);
            check("Malformed form encoding returns a clear error", response.status == 400
                    && response.body.contains("submitted form contains invalid input"));

            response = api(studentPort, "POST", "/api/student/login",
                    form("studentId", student.getId(), "password", "wrong"), null);
            check("Student login rejects an incorrect password with a clear error", response.status == 401
                    && response.body.contains("No student record found"));

            response = api(studentPort, "POST", "/api/student/login",
                    form("studentId", student.getId(), "password", student.getPassword()), null);
            String studentToken = jsonField(response.body, "token");
            check("Student login succeeds and returns a session", response.status == 200 && !studentToken.isEmpty());

            response = api(studentPort, "GET", "/api/student/ballot", "", studentToken);
            check("Student cannot access a ballot before voting opens", response.status == 409
                    && response.body.contains("Voting is not open"));

            response = api(adminPort, "POST", "/api/admin/login", form("pin", "wrong"), null);
            check("Admin login rejects an incorrect PIN with a clear error", response.status == 401
                    && response.body.contains("Incorrect PIN"));
            response = api(adminPort, "POST", "/api/admin/login", form("pin", "1234"), null);
            String adminToken = jsonField(response.body, "token");
            check("Admin login succeeds and returns a session", response.status == 200 && !adminToken.isEmpty());

            response = api(adminPort, "POST", "/api/admin/open", "", adminToken);
            check("Admin opens voting through the election app", response.status == 200
                    && response.body.contains("\"status\":\"OPEN\""));
            response = api(studentPort, "GET", "/api/student/ballot", "", studentToken);
            check("Signed-in student receives the open ballot", response.status == 200
                    && response.body.contains("\"positions\""));

            Position firstPosition = election.positionsFor(student).get(0);
            List<Candidate> candidates = firstPosition.getCandidates();
            if (firstPosition.getMaxChoices() == 1 && candidates.size() > 1) {
                response = api(studentPort, "POST", "/api/student/vote",
                        form("candidate", String.valueOf(candidates.get(0).getId()),
                                "candidate", String.valueOf(candidates.get(1).getId())), studentToken);
                check("HTTP layer catches an over-limit ballot", response.status == 400
                        && response.body.contains("Too many choices"));
            } else {
                check("HTTP layer has a multi-candidate position for the limit check", false);
            }

            response = api(studentPort, "POST", "/api/student/vote", form("candidate", "not-a-number"), studentToken);
            check("HTTP layer returns a clear message for nonnumeric candidate input", response.status == 400
                    && response.body.contains("Candidate selection is invalid"));

            response = api(studentPort, "POST", "/api/student/vote",
                    form("candidate", String.valueOf(candidates.get(0).getId())), studentToken);
            check("Valid ballot is accepted through the student endpoint", response.status == 200
                    && Boolean.TRUE.equals(election.findStudent(student.getId()).hasVoted()));

            response = api(adminPort, "POST", "/api/admin/close", "", adminToken);
            check("Admin closes voting through the election app", response.status == 200
                    && response.body.contains("\"status\":\"CLOSED\""));
            response = api(studentPort, "POST", "/api/student/login",
                    form("studentId", student.getId(), "password", student.getPassword()), null);
            studentToken = jsonField(response.body, "token");
            response = api(studentPort, "POST", "/api/student/vote",
                    form("candidate", String.valueOf(candidates.get(0).getId())), studentToken);
            check("HTTP layer rejects a vote after closing", response.status == 400
                    && response.body.contains("Voting is not open"));
            response = api(studentPort, "GET", "/api/results", "", null);
            check("Results are published after the admin closes voting", response.status == 200
                    && response.body.contains("\"available\":true"));
            response = api(adminPort, "POST", "/api/admin/reset", "", adminToken);
            check("Admin reset starts a clean setup through the election app", response.status == 200
                    && response.body.contains("\"status\":\"SETUP\""));
        } finally {
            studentServer.stop(0);
            adminServer.stop(0);
        }
    }

    private static void testCsvRecoveryMessages() throws Exception {
        System.out.println();
        System.out.println("--- Missing and damaged CSV files ---");
        Path missingDir = Files.createTempDirectory("voting-missing-csv");
        for (String file : new String[]{"students", "election", "positions", "candidates"}) {
            Files.copy(Path.of("data", file + ".csv"), missingDir.resolve(file + ".csv"));
        }
        checkLoadError("A missing CSV file produces a clear startup message", missingDir, "Missing data file: admins.csv");

        Path damagedDir = Files.createTempDirectory("voting-damaged-csv");
        for (String file : new String[]{"students", "admins", "election", "positions", "candidates"}) {
            Files.copy(Path.of("data", file + ".csv"), damagedDir.resolve(file + ".csv"));
        }
        Files.writeString(damagedDir.resolve("students.csv"),
                "student_id,name,password,year_level,block,program,voting_status\n123,Incomplete\n",
                StandardCharsets.UTF_8);
        checkLoadError("A damaged CSV row produces a clear startup message", damagedDir, "Damaged row 2 in students.csv");

        Path badHeaderDir = Files.createTempDirectory("voting-bad-header");
        for (String file : new String[]{"students", "admins", "election", "positions", "candidates"}) {
            Files.copy(Path.of("data", file + ".csv"), badHeaderDir.resolve(file + ".csv"));
        }
        Files.writeString(badHeaderDir.resolve("positions.csv"), "wrong_header\n1,President\n", StandardCharsets.UTF_8);
        checkLoadError("A damaged CSV header produces a clear startup message", badHeaderDir,
                "Invalid or missing header in positions.csv");
    }

    private static void checkLoadError(String name, Path folder, String expectedMessage) {
        try {
            new Election(folder);
            check(name, false);
        } catch (java.io.IOException e) {
            check(name, e.getMessage().contains(expectedMessage));
        }
    }

    private static String form(String... pairs) throws Exception {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < pairs.length; i += 2) {
            if (text.length() > 0) text.append('&');
            text.append(URLEncoder.encode(pairs[i], StandardCharsets.UTF_8));
            text.append('=');
            text.append(URLEncoder.encode(pairs[i + 1], StandardCharsets.UTF_8));
        }
        return text.toString();
    }

    private static ApiResponse api(int port, String method, String path, String body, String token) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) URI.create("http://127.0.0.1:" + port + path)
                .toURL().openConnection();
        connection.setRequestMethod(method);
        if (token != null) connection.setRequestProperty("X-Token", token);
        if (method.equals("POST")) {
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=utf-8");
            connection.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
        }
        int status = connection.getResponseCode();
        InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        stream.transferTo(output);
        connection.disconnect();
        return new ApiResponse(status, output.toString(StandardCharsets.UTF_8));
    }

    private static String jsonField(String json, String field) {
        String prefix = "\"" + field + "\":\"";
        int start = json.indexOf(prefix);
        if (start < 0) return "";
        start += prefix.length();
        int end = json.indexOf('"', start);
        return end < 0 ? "" : json.substring(start, end);
    }

    private static class ApiResponse {
        final int status;
        final String body;

        ApiResponse(int status, String body) {
            this.status = status;
            this.body = body;
        }
    }

    private static List<Student> studentsOf(Election election) {
        List<Student> list = new ArrayList<>();
        for (int i = 0; ; i++) {
            Student s = election.findStudent(String.valueOf(202601232 + i));
            if (s == null) break;
            list.add(s);
        }
        return list;
    }

    private static Election smallElection() throws Exception {
        Path dir = Files.createTempDirectory("voting-results-rules");
        for (String file : new String[]{"students", "admins", "election", "positions", "candidates"}) {
            Files.copy(Path.of("data", file + ".csv"), dir.resolve(file + ".csv"));
        }
        String studentRows = "student_id,name,password,year_level,block,program,voting_status\n"
                + "900001,Ana One,pass1,1,A,BSIT,NOT_VOTED\n"
                + "900002,Ben Two,pass2,2,B,BSCS,NOT_VOTED\n"
                + "900003,Cam Three,pass3,3,A,BSIT,NOT_VOTED\n";
        Files.writeString(dir.resolve("students.csv"), studentRows, StandardCharsets.UTF_8);
        return new Election(dir);
    }

    private static Map<?, ?> findResultByTitle(List<?> positions, String title) {
        for (Object item : positions) {
            Map<?, ?> position = (Map<?, ?>) item;
            if (title.equals(position.get("title"))) return position;
        }
        throw new IllegalStateException("Missing position result: " + title);
    }

    private static Map<?, ?> findGroup(List<?> groups, String label) {
        for (Object item : groups) {
            Map<?, ?> group = (Map<?, ?>) item;
            if (label.equals(group.get("label"))) return group;
        }
        return null;
    }

    private static Election copyElection(String label) throws Exception {
        Path dir = Files.createTempDirectory("voting-rule-" + label);
        for (String file : new String[]{"students", "admins", "election", "positions", "candidates"}) {
            Files.copy(Path.of("data", file + ".csv"), dir.resolve(file + ".csv"));
        }
        return new Election(dir);
    }

    private static Position positionWithCandidate(int positionId, String title, int candidateId, String name) {
        Position position = new GeneralPosition(positionId, title);
        position.addCandidate(new Candidate(candidateId, name, title, 0));
        return position;
    }
}
