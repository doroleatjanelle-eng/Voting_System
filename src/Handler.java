import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class Handler implements HttpHandler {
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
