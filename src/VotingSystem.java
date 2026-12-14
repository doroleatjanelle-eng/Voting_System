import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public class Election {
    static final String[] PROGRAMS = {"BSIT", "BSCS", "BSIS", "BTVTED", "BSAIS", "BSE", "BSA", "BPA"};
    static final String SETUP = "SETUP";
    static final String OPEN = "OPEN";
    static final String CLOSED = "CLOSED";

    private final Path folder;
    private final List<Student> students = new ArrayList<>();
    private final List<Position> positions = new ArrayList<>();
    private final List<Admin> admins = new ArrayList<>();
    private String title;
    private String startTime; 
    private String endTime;
    private String status;

    Election(Path folder) throws IOException {
        this.folder = folder;
        try {
            loadStudents();
            loadAdmins();
            loadElectionDetails();
            loadPositionsAndCandidates();
        } catch (IOException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IOException("Election data is damaged or invalid. Check the CSV values and restart the program.", e);
        }
    }

   

    private void loadStudents() throws IOException {
        for (String[] row : Csv.read(folder.resolve("students.csv"),
                "student_id,name,password,year_level,block,program,voting_status")) {
            // row: student_id, name, password, year_level, block, program, voting_status
            students.add(new Student(row[0], row[1], row[2], Integer.parseInt(row[3]), row[4], row[5],
                    VotingStatus.valueOf(row[6])));
        }
        if (students.isEmpty()) {
            throw new IOException("students.csv has no student records. Restore the student data and restart.");
        }
    }

    private void loadAdmins() throws IOException {
        for (String[] row : Csv.read(folder.resolve("admins.csv"), "admin_id,name,pin")) {
            admins.add(new Admin(row[0], row[1], row[2]));
        }
        if (admins.isEmpty()) {
            throw new IOException("admins.csv has no administrator records. Add an admin row and restart.");
        }
    }

    private void loadElectionDetails() throws IOException {
        List<String[]> rows = Csv.read(folder.resolve("election.csv"), "title,start_time,end_time,status");
        if (rows.size() != 1) {
            throw new IOException("election.csv must contain exactly one election record.");
        }
        String[] row = rows.get(0);
        title = row[0];
        startTime = row[1];
        endTime = row[2];
        status = row[3];
        if (title.isBlank() || !(status.equals(SETUP) || status.equals(OPEN) || status.equals(CLOSED))) {
            throw new IOException("election.csv has an empty title or invalid election status.");
        }
    }

    private void loadPositionsAndCandidates() throws IOException {
        for (String[] row : Csv.read(folder.resolve("positions.csv"), "position_id,title")) {
            positions.add(PositionFactory.create(Integer.parseInt(row[0]), row[1]));
        }
        for (String[] row : Csv.read(folder.resolve("candidates.csv"), "candidate_id,position_id,name,votes")) {
          
            for (Position position : positions) {
                if (position.getId() == Integer.parseInt(row[1])) {
                    position.addCandidate(new Candidate(Integer.parseInt(row[0]), row[2], position.getTitle(),
                            Integer.parseInt(row[3])));
                }
            }
        }
    }



    private void saveStudents() {
        List<String[]> rows = new ArrayList<>();
        for (Student student : students) {
            rows.add(new String[]{student.getId(), student.getName(), student.getPassword(),
                    String.valueOf(student.getYear()), student.getBlock(), student.getProgram(),
                    student.getStatus().name()});
        }
        save("students.csv", "student_id,name,password,year_level,block,program,voting_status", rows);
    }

    private void saveElectionDetails() {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{title, startTime, endTime, status});
        save("election.csv", "title,start_time,end_time,status", rows);
    }

    private void savePositionsAndCandidates() {
        List<String[]> positionRows = new ArrayList<>();
        List<String[]> candidateRows = new ArrayList<>();
        for (Position position : positions) {
            positionRows.add(new String[]{String.valueOf(position.getId()), position.getTitle()});
            for (Candidate candidate : position.getCandidates()) {
                candidateRows.add(new String[]{String.valueOf(candidate.getId()), String.valueOf(position.getId()),
                        candidate.getName(), String.valueOf(candidate.getVotes())});
            }
        }
        save("positions.csv", "position_id,title", positionRows);
        save("candidates.csv", "candidate_id,position_id,name,votes", candidateRows);
    }

    private void save(String fileName, String header, List<String[]> rows) {
        try {
            Csv.write(folder.resolve(fileName), header, rows);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save " + fileName + ". Close it if it is open in Excel.");
        }
    }



    synchronized Student findStudent(String studentNumber) {
        for (Student student : students) {
            if (student.getId().equals(studentNumber.trim())) {
                return student;
            }
        }
        return null;
    }


    synchronized Student login(String studentNumber, String password) {
        Student student = findStudent(studentNumber);
        if (student != null && student.authenticate(password)) {
            return student;
        }
        return null;
    }

    synchronized boolean checkAdminPin(String pin) {
        for (Admin admin : admins) {
            if (admin.authenticate(pin)) {
                return true;
            }
        }
        return false;
    }


  
    synchronized List<Position> positionsFor(Student student) {
        List<Position> allowed = new ArrayList<>();
        for (Position position : positions) {
            if (position.isOpenTo(student)) {
                allowed.add(position);
            }
        }
        return allowed;
    }

    synchronized void abstain(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("Student is required.");
        }
        checkVotingIsOpen();
        student.markAsAbstained();
        saveStudents();
    }

    synchronized void vote(Student student, List<Integer> candidateIds) {
        if (student == null) {
            throw new IllegalArgumentException("Student is required.");
        }
        if (candidateIds == null) {
            throw new IllegalArgumentException("Ballot choices are required.");
        }
        for (Integer candidateId : candidateIds) {
            if (candidateId == null) {
                throw new IllegalArgumentException("Ballot contains an invalid candidate.");
            }
        }
        checkVotingIsOpen();
        if (!student.canVote()) {
            throw new IllegalStateException("You have already taken part in this election.");
        }

        List<Candidate> chosen = new ArrayList<>();
        for (Position position : positionsFor(student)) {
            int choices = 0;
            for (int candidateId : candidateIds) {
                Candidate candidate = position.findCandidate(candidateId);
                if (candidate != null) {
                    chosen.add(candidate);
                    choices++;
                }
            }
            if (choices > position.getMaxChoices()) {
                throw new IllegalArgumentException("Too many choices for " + position.getTitle() + ".");
            }
        }
        if (chosen.isEmpty()) {
            throw new IllegalArgumentException("Select at least one candidate, or choose Abstain.");
        }

        if (chosen.size() != candidateIds.size() || chosen.stream().distinct().count() != chosen.size()) {
            throw new IllegalArgumentException("Invalid ballot.");
        }

        student.markAsVoted();
        for (Candidate candidate : chosen) {
            candidate.addVote();
        }
        saveStudents();
        savePositionsAndCandidates();
    }

    private void checkVotingIsOpen() {
        if (!isOpen()) {
            throw new IllegalStateException("Voting is not open.");
        }
    }


    synchronized void saveSetup(String newTitle, String newStart, String newEnd, List<Position> newPositions) {
        if (!status.equals(SETUP)) {
            throw new IllegalStateException("Election setup is locked.");
        }
        if (newTitle.isBlank()) {
            throw new IllegalArgumentException("Election title cannot be empty.");
        }
        checkNoComma(newTitle);
        checkTime(newStart);
        checkTime(newEnd);
        List<String> titles = new ArrayList<>();
        for (Position position : newPositions) {
            checkNoComma(position.getTitle());
            if (titles.contains(position.getTitle().toLowerCase())) {
                throw new IllegalArgumentException("Position \"" + position.getTitle() + "\" is listed twice.");
            }
            titles.add(position.getTitle().toLowerCase());
            for (Candidate candidate : position.getCandidates()) {
                checkNoComma(candidate.getName());
            }
        }
        title = newTitle.trim();
        startTime = newStart;
        endTime = newEnd;
        positions.clear();
        positions.addAll(newPositions);
        saveElectionDetails();
        savePositionsAndCandidates();
    }

    private void checkNoComma(String text) {
        if (text.contains(",")) {
            throw new IllegalArgumentException("Please do not use commas: " + text);
        }
    }

    private void checkTime(String time) {
        if (time.isEmpty()) {
            return;
        }
        try {
            LocalDateTime.parse(time);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date or time.");
        }
    }

    private boolean hasValidTimes() {
        if (startTime.isEmpty() || endTime.isEmpty()) {
            return false;
        }
        return LocalDateTime.parse(endTime).isAfter(LocalDateTime.parse(startTime));
    }

    synchronized void open() {
        if (!status.equals(SETUP)) {
            throw new IllegalStateException("Voting can only be opened from setup.");
        }
        if (!hasValidTimes()) {
            throw new IllegalStateException("Start time must be before end time.");
        }
        if (positions.isEmpty()) {
            throw new IllegalStateException("Add at least one position.");
        }
        for (Position position : positions) {
            if (position.getCandidates().isEmpty()) {
                throw new IllegalStateException(position.getTitle() + " needs at least one candidate.");
            }
        }
        status = OPEN;
        saveElectionDetails();
    }

    synchronized void close() {
        checkVotingIsOpen();
        status = CLOSED;
        saveElectionDetails();
    }

    synchronized void reset() {
        if (!status.equals(CLOSED)) {
            throw new IllegalStateException("Close voting before starting a new election.");
        }
        for (Student student : students) {
            student.resetStatus();
        }
        for (Position position : positions) {
            for (Candidate candidate : position.getCandidates()) {
                candidate.clearVotes();
            }
        }
        status = SETUP;
        saveStudents();
        saveElectionDetails();
        savePositionsAndCandidates();
    }


    synchronized String getTitle() {
        return title;
    }

    synchronized String getStatus() {
        return status;
    }

    synchronized boolean isOpen() {
        return status.equals(OPEN);
    }

    synchronized List<Person> sampleRoster() {
        List<Person> roster = new ArrayList<>();
        roster.add(admins.get(0));
        roster.add(students.get(0));
        for (Position position : positions) {
            if (!position.getCandidates().isEmpty()) {
                roster.add(position.getCandidates().get(0));
                break;
            }
        }
        return roster;
    }

    synchronized Map<String, Object> setupView() {
        List<Object> positionList = new ArrayList<>();
        for (Position position : positions) {
            List<String> names = new ArrayList<>();
            for (Candidate candidate : position.getCandidates()) {
                names.add(candidate.getName());
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", position.getTitle());
            item.put("program", position.getProgram());
            item.put("candidates", names);
            positionList.add(item);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("title", title);
        data.put("start", startTime);
        data.put("end", endTime);
        data.put("status", status);
        data.put("positions", positionList);
        data.put("programs", List.of(PROGRAMS));
        return data;
    }

    synchronized Map<String, Object> stats() {
        int voted = 0;
        int abstained = 0;
        for (Student student : students) {
            if (student.hasVoted()) {
                voted++;
            }
            if (student.hasAbstained()) {
                abstained++;
            }
        }
        int participated = voted + abstained;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", status);
        data.put("start", startTime);
        data.put("end", endTime);
        data.put("eligible", students.size());
        data.put("participated", participated);
        data.put("voted", voted);
        data.put("abstained", abstained);
        data.put("notVoted", students.size() - participated);
        data.put("turnout", percent(participated, students.size()));

        data.put("recognized", participated * 2 >= students.size());
        return data;
    }


    synchronized Map<String, Object> results() {
        if (!status.equals(CLOSED)) {
            Map<String, Object> hidden = new LinkedHashMap<>();
            hidden.put("available", false);
            hidden.put("status", status);
            return hidden;
        }
        Map<String, Object> data = stats();
        boolean recognized = (boolean) data.get("recognized");

        List<Object> byYearBlock = new ArrayList<>();
        for (int year = 1; year <= 4; year++) {
            for (String block : new String[]{"A", "B"}) {
                List<Student> group = new ArrayList<>();
                for (Student student : students) {
                    if (student.getYear() == year && student.getBlock().equals(block)) {
                        group.add(student);
                    }
                }
                byYearBlock.add(groupTurnout("Year " + year + " / Block " + block, group));
            }
        }

        List<Object> byProgram = new ArrayList<>();
        for (String program : PROGRAMS) {
            List<Student> group = new ArrayList<>();
            for (Student student : students) {
                if (student.getProgram().equals(program)) {
                    group.add(student);
                }
            }
            byProgram.add(groupTurnout(program, group));
        }

        List<Object> positionResults = new ArrayList<>();
        for (Position position : positions) {
            positionResults.add(positionResult(position, recognized));
        }

        data.put("available", true);
        data.put("byYearBlock", byYearBlock);
        data.put("byProgram", byProgram);
        data.put("positions", positionResults);
        return data;
    }

    private Map<String, Object> groupTurnout(String label, List<Student> group) {
        int voted = 0;
        int abstained = 0;
        for (Student student : group) {
            if (student.hasVoted()) {
                voted++;
            }
            if (student.hasAbstained()) {
                abstained++;
            }
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("label", label);
        data.put("voted", voted);
        data.put("abstained", abstained);
        data.put("total", group.size());
        return data;
    }

    private Map<String, Object> positionResult(Position position, boolean recognized) {
        int highest = position.getHighestVotes();
        int leaders = 0; 
        for (Candidate candidate : position.getCandidates()) {
            if (candidate.getVotes() == highest) {
                leaders++;
            }
        }

        List<Object> candidates = new ArrayList<>();
        for (Candidate candidate : position.getCandidates()) {
            String mark = "";
            if (recognized && highest > 0 && candidate.getVotes() == highest) {
                if (leaders == 1) {
                    mark = "WINNER";
                } else {
                    mark = "TIE";
                }
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", candidate.getName());
            item.put("votes", candidate.getVotes());
            item.put("percent", percent(candidate.getVotes(), position.getTotalVotes()));
            item.put("mark", mark);
            candidates.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("title", position.getTitle());
        data.put("candidates", candidates);
        return data;
    }


    private double percent(int part, int whole) {
        if (whole == 0) {
            return 0;
        }
        return Math.round(part * 1000.0 / whole) / 10.0;
    }
}
