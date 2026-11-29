public class AdminScreen extends Screen {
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
