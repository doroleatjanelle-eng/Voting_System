public class CONSOLE_VOTING_SYSTEM {
    public static void main(String[] args) {
        Input input = new Input();
        Election election = new Election();

        Screen voting = new VotingScreen(input, election);
        Screen results = new ResultsScreen(input, election);
        Screen admin = new AdminScreen(input, election);
        }
      }
