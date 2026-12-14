import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Path;

public class VotingSystem {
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
