import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VotingSystemAll {

    public static void main(String[] args) throws IOException {
        VotingSystem.main(args);
    }

    
    static class VotingSystem {
        public static void main(String[] args) throws IOException {
            Election election;
            try {
                election = new Election(Path.of("data"));
            } catch (IOException e) {
                System.err.println("Voting system could not start: " + e.getMessage());
                return;
            }

            startWebsite(election, 8080, false); 
            startWebsite(election, 8081, true);  

            System.out.println();
            System.out.println(election.getTitle().toUpperCase());
            System.out.println("Student voting page : http://localhost:8080");
            System.out.println("Admin page          : http://localhost:8081");
            System.out.println();
            System.out.println("People loaded (one of each kind):");
            for (Person person : election.sampleRoster()) {
                System.out.println("  " + person.getSummary());
            }
            System.out.println();
            System.out.println("Press Ctrl+C to stop.");
        }

   
        private static void startWebsite(Election election, int port, boolean adminMode) throws IOException {
            InetSocketAddress address = new InetSocketAddress(InetAddress.getLoopbackAddress(), port);
            HttpServer server = HttpServer.create(address, 0);
            server.createContext("/", new Handler(election, adminMode));
            server.start();
        }
    }

    
    static enum VotingStatus {
        NOT_VOTED,
        VOTED,
        ABSTAINED
    }

    
    static abstract class Person {
        private final String name;

        Person(String name) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Name cannot be empty.");
            }
            this.name = name.trim();
        }

        String getName() {
            return name;
        }

      
        abstract String getRole();

        abstract String getDescription();

        boolean authenticate(String secret) {
            return false;
        }

        String getSummary() {
            return name + " (" + getRole() + ") - " + getDescription();
        }
    }

   
    static class Student extends Person {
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

  
    static class Admin extends Person {
        private final String id;
        private final String pin;

        Admin(String id, String name, String pin) {
            super(name);
            this.id = id;
            this.pin = pin;
        }

        String getId() {
            return id;
        }

        String getPin() {
            return pin;
        }

        @Override
        String getRole() {
            return "Administrator";
        }

        @Override
        boolean authenticate(String typedPin) {
            return pin.equals(typedPin);
        }

        @Override
        String getDescription() {
            return "Election administrator";
        }
    }

  
    static class Candidate extends Person {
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

   
    static abstract class Position {
        private final int id;
        private final String title;
        private final List<Candidate> candidates = new ArrayList<>();

        Position(int id, String title) {
            if (title == null || title.trim().isEmpty()) {
                throw new IllegalArgumentException("Position title cannot be empty.");
            }
            this.id = id;
            this.title = title.trim();
        }

        int getId() {
            return id;
        }

        String getTitle() {
            return title;
        }

        
        abstract int getMaxChoices();

        
        abstract boolean isOpenTo(Student student);

       
        String getProgram() {
            return null;
        }

        List<Candidate> getCandidates() {
            return candidates;
        }

        void addCandidate(Candidate newCandidate) {
            for (Candidate candidate : candidates) {
                if (candidate.getName().equalsIgnoreCase(newCandidate.getName())) {
                    throw new IllegalArgumentException("Candidates must be different people.");
                }
            }
            candidates.add(newCandidate);
        }

        
        Candidate findCandidate(int candidateId) {
            for (Candidate candidate : candidates) {
                if (candidate.getId() == candidateId) {
                    return candidate;
                }
            }
            return null;
        }

        int getTotalVotes() {
            int total = 0;
            for (Candidate candidate : candidates) {
                total = total + candidate.getVotes();
            }
            return total;
        }

        int getHighestVotes() {
            int highest = 0;
            for (Candidate candidate : candidates) {
                if (candidate.getVotes() > highest) {
                    highest = candidate.getVotes();
                }
            }
            return highest;
        }
    }

    
    static class GeneralPosition extends Position {
        GeneralPosition(int id, String title) {
            super(id, title);
        }

        @Override
        int getMaxChoices() {
            return 1;
        }

        @Override
        boolean isOpenTo(Student student) {
            return true;
        }
    }

    
    static class RepresentativePosition extends Position {
        static final String PREFIX = "Representative: ";

        private final String program;

        RepresentativePosition(int id, String program) {
            super(id, PREFIX + program);
            if (program == null || program.trim().isEmpty()) {
                throw new IllegalArgumentException("Program cannot be empty.");
            }
            this.program = program.trim();
        }

        @Override
        int getMaxChoices() {
            return 2;
        }

        @Override
        String getProgram() {
            return program;
        }

        @Override
        boolean isOpenTo(Student student) {
            return program.equalsIgnoreCase(student.getProgram());
        }
    }

    
    static class PositionFactory {
        static Position create(int id, String title) {
            if (title.startsWith(RepresentativePosition.PREFIX)) {
               
                String program = title.substring(RepresentativePosition.PREFIX.length());
                return new RepresentativePosition(id, program);
            }
            return new GeneralPosition(id, title);
        }
    }

    static class Election {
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

    
    static class Handler implements HttpHandler {
        private final Election election;
        private final boolean adminMode; 

        private final Map<String, String> sessions = new ConcurrentHashMap<>();

        Handler(Election election, boolean adminMode) {
            this.election = election;
            this.adminMode = adminMode;
        }

        
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                String address = exchange.getRequestURI().getPath();
                if (address.equals("/")) {
                    byte[] page = Files.readAllBytes(Path.of("Voting_System.html"));
                    send(exchange, 200, "text/html", page);
                } else {
                    Object answer = answer(exchange, address);
                    sendData(exchange, 200, answer);
                }
            } catch (ApiException e) {
                sendError(exchange, e.status, e.getMessage());
            } catch (IllegalArgumentException | IllegalStateException e) {
                sendError(exchange, 400, e.getMessage());
            } catch (Exception e) {
                e.printStackTrace();
                sendError(exchange, 500, "Something went wrong on the server.");
            } finally {
                exchange.close();
            }
        }

        
        private Object answer(HttpExchange exchange, String address) throws IOException {
            if (address.equals("/api/mode")) {
                return reply("mode", adminMode ? "admin" : "student");
            }
            if (address.equals("/api/state")) {
                return election.stats();
            }
            if (address.equals("/api/results")) {
                return election.results();
            }
            if (adminMode && address.startsWith("/api/admin/")) {
                return adminRequest(exchange, address);
            }
            if (!adminMode && address.startsWith("/api/student/")) {
                return studentRequest(exchange, address);
            }
            throw new ApiException(404, "Not found.");
        }


        private Object studentRequest(HttpExchange exchange, String address) throws IOException {
            if (address.equals("/api/student/login")) {
                return studentLogin(readForm(exchange));
            }

           
            Student student = signedInStudent(exchange);

            switch (address) {
                case "/api/student/ballot":
                    return ballot(student);
                case "/api/student/vote":
                    requirePost(exchange);
                    List<Integer> candidateIds = new ArrayList<>();
                    for (String id : values(readForm(exchange), "candidate")) {
                        try {
                            candidateIds.add(Integer.parseInt(id));
                        } catch (NumberFormatException e) {
                            throw new IllegalArgumentException("Candidate selection is invalid. Please choose from the ballot.");
                        }
                    }
                    election.vote(student, candidateIds);
                    return signOut(exchange);
                case "/api/student/abstain":
                    requirePost(exchange);
                    election.abstain(student);
                    return signOut(exchange);
                case "/api/student/logout":
                    return signOut(exchange);
                default:
                    throw new ApiException(404, "Not found.");
            }
        }

        private Object studentLogin(Map<String, List<String>> form) {
            Student student = election.login(value(form, "studentId"), value(form, "password"));
            if (student == null) {
                throw new ApiException(401, "No student record found. Check your student number and password.");
            }
            Map<String, Object> data = reply("token", newSession(student.getId()));
            data.put("name", student.getName());
            data.put("program", student.getProgram());
            data.put("votingStatus", student.getStatus().name());
            data.put("electionStatus", election.getStatus());
            return data;
        }

        private Object ballot(Student student) {
            if (!election.isOpen()) {
                throw new ApiException(409, "Voting is not open.");
            }
            if (!student.canVote()) {
                throw new ApiException(409, "You have already taken part in this election.");
            }
            List<Object> positions = new ArrayList<>();
            for (Position position : election.positionsFor(student)) {
                List<Object> candidates = new ArrayList<>();
                for (Candidate candidate : position.getCandidates()) {
                    Map<String, Object> item = reply("id", candidate.getId());
                    item.put("name", candidate.getName());
                    item.put("description", candidate.getDescription());
                    candidates.add(item);
                }
                Map<String, Object> item = reply("title", position.getTitle());
                item.put("max", position.getMaxChoices());
                item.put("program", position.getProgram());
                item.put("candidates", candidates);
                positions.add(item);
            }
            return reply("positions", positions);
        }

        private Student signedInStudent(HttpExchange exchange) {
            String studentNumber = sessions.get(token(exchange));
            if (studentNumber == null) {
                throw new ApiException(401, "Please sign in again.");
            }
            return election.findStudent(studentNumber);
        }

        

        private Object adminRequest(HttpExchange exchange, String address) throws IOException {
            if (address.equals("/api/admin/login")) {
                if (!election.checkAdminPin(value(readForm(exchange), "pin"))) {
                    throw new ApiException(401, "Incorrect PIN. Access denied. Check your PIN and try again.");
                }
                return reply("token", newSession("admin"));
            }

            if (!"admin".equals(sessions.get(token(exchange)))) {
                throw new ApiException(401, "Please sign in again.");
            }

            switch (address) {
                case "/api/admin/setup":
                    return election.setupView();
                case "/api/admin/save":
                    requirePost(exchange);
                    saveSetup(readForm(exchange));
                    return election.setupView();
                case "/api/admin/open":
                    requirePost(exchange);
                    election.open();
                    return election.stats();
                case "/api/admin/close":
                    requirePost(exchange);
                    election.close();
                    return election.stats();
                case "/api/admin/reset":
                    requirePost(exchange);
                    election.reset();
                    return election.stats();
                case "/api/admin/stats":
                    return election.stats();
                case "/api/admin/logout":
                    return signOut(exchange);
                default:
                    throw new ApiException(404, "Not found.");
            }
        }

        
        private void saveSetup(Map<String, List<String>> form) {
            List<Position> positions = new ArrayList<>();
            int candidateId = 1;
            for (String text : values(form, "position")) {
                String[] lines = text.split("\n");
                Position position = PositionFactory.create(positions.size() + 1, lines[0].trim());
                for (int i = 1; i < lines.length; i++) {
                    if (!lines[i].isBlank()) {
                        position.addCandidate(new Candidate(candidateId, lines[i], position.getTitle(), 0));
                        candidateId++;
                    }
                }
                positions.add(position);
            }
            election.saveSetup(value(form, "title"), value(form, "start"), value(form, "end"), positions);
        }

        
        private Map<String, Object> reply(String name, Object value) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put(name, value);
            return data;
        }

        private String newSession(String owner) {
            String token = UUID.randomUUID().toString(); 
            sessions.put(token, owner);
            return token;
        }

        private String token(HttpExchange exchange) {
            String token = exchange.getRequestHeaders().getFirst("X-Token");
            return token == null ? "" : token;
        }

        private Object signOut(HttpExchange exchange) {
            sessions.remove(token(exchange));
            return reply("ok", true);
        }

        
        private void requirePost(HttpExchange exchange) {
            if (!exchange.getRequestMethod().equals("POST")) {
                throw new ApiException(405, "Not allowed.");
            }
        }

        
        private Map<String, List<String>> readForm(HttpExchange exchange) throws IOException {
            requirePost(exchange);
            String text = new String(exchange.getRequestBody().readNBytes(100_000), StandardCharsets.UTF_8);
            Map<String, List<String>> form = new LinkedHashMap<>();
            for (String pair : text.split("&")) {
                String[] parts = pair.split("=", 2);
                if (parts.length == 2) {
                    String name;
                    String value;
                    try {
                        name = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
                        value = URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
                    } catch (IllegalArgumentException e) {
                        throw new IllegalArgumentException("The submitted form contains invalid input. Please check your entries.");
                    }
                    form.computeIfAbsent(name, key -> new ArrayList<>()).add(value);
                }
            }
            return form;
        }

        
        private List<String> values(Map<String, List<String>> form, String name) {
            return form.getOrDefault(name, new ArrayList<>());
        }

       
        private String value(Map<String, List<String>> form, String name) {
            List<String> list = values(form, name);
            return list.isEmpty() ? "" : list.get(0);
        }

        private void sendData(HttpExchange exchange, int status, Object data) throws IOException {
            send(exchange, status, "application/json", Json.write(data).getBytes(StandardCharsets.UTF_8));
        }

        private void sendError(HttpExchange exchange, int status, String message) throws IOException {
            sendData(exchange, status, reply("error", message));
        }

        private void send(HttpExchange exchange, int status, String type, byte[] content) throws IOException {
            exchange.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.sendResponseHeaders(status, content.length);
            exchange.getResponseBody().write(content);
        }
    }

    
    static class ApiException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        final int status;

        ApiException(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    
    static class Csv {

      
        static List<String[]> read(Path file, String expectedHeader) throws IOException {
            if (!Files.isRegularFile(file)) {
                throw new IOException("Missing data file: " + file.getFileName() + ". Restore it to the data folder and restart.");
            }
            List<String> lines;
            try {
                lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IOException("Could not read " + file.getFileName() + ". Check that it is a valid UTF-8 CSV file.", e);
            }
            if (lines.isEmpty() || !lines.get(0).trim().equals(expectedHeader)) {
                throw new IOException("Invalid or missing header in " + file.getFileName() + ". Restore the original CSV header.");
            }
            List<String[]> rows = new ArrayList<>();
            int expectedColumns = expectedHeader.split(",", -1).length;
            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i);
                if (!line.isBlank()) {
                    String[] row = line.split(",", -1);
                    if (row.length != expectedColumns) {
                        throw new IOException("Damaged row " + (i + 1) + " in " + file.getFileName()
                                + ". Check that every row has " + expectedColumns + " columns.");
                    }
                    rows.add(row);
                }
            }
            return rows;
        }

        static void write(Path file, String header, List<String[]> rows) throws IOException {
            List<String> lines = new ArrayList<>();
            lines.add(header);
            for (String[] row : rows) {
                lines.add(String.join(",", row));
            }
           
            Path temporary = Path.of(file + ".tmp");
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

   
    static class Json {

        static String write(Object value) {
            if (value == null) {
                return "null";
            }
            if (value instanceof Number || value instanceof Boolean) {
                return value.toString();
            }
            if (value instanceof List) {
                String items = "";
                for (Object item : (List<?>) value) {
                    items = addComma(items) + write(item);
                }
                return "[" + items + "]";
            }
            if (value instanceof Map) {
                String pairs = "";
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                    pairs = addComma(pairs) + quote(entry.getKey().toString()) + ":" + write(entry.getValue());
                }
                return "{" + pairs + "}";
            }
            return quote(value.toString());
        }

        private static String addComma(String text) {
            if (text.isEmpty()) {
                return text;
            }
            return text + ",";
        }

       
        private static String quote(String text) {
            String safe = text.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
            return "\"" + safe + "\"";
        }
    }
}
