public class Input {
    private Scanner scanner;

    public Input() {
        scanner = new Scanner(System.in);
    }

    public String ask(String question) {
        System.out.println(question + ":");
        return scanner.nextLine().trim();
    }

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

