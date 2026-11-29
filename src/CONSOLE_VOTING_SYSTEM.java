public class CONSOLE_VOTING_SYSTEM {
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
