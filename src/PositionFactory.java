public class Student extends Person {
    private String studentNumber;
    private String email;
    private int year;
    private String block;
    private boolean voted = false;

    public Student(String studentNumber, String name, String email, int year, String block) {
        super(name); 
        if (studentNumber == null || studentNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Student number cannot be empty.");
        }
        if (email == null || email.indexOf("@") < 1) {
            throw new IllegalArgumentException("Email is not valid.");
        }
        if (year < 1 || year > 4) {
            throw new IllegalArgumentException("Year must be from 1 to 4.");
        }
        if (block == null || !(block.equals("A") || block.equals("B"))) {
            throw new IllegalArgumentException("Block must be A or B.");
        }
        this.studentNumber = studentNumber;
        this.email = email;
        this.year = year;
        this.block = block;
    }

    public String getStudentNumber() {
        return studentNumber;
    }

    
    public String getHiddenEmail() {
        return email.charAt(0) + "***" + email.substring(email.indexOf("@"));
    }

    public int getYear() {
        return year;
    }

    public String getBlock() {
        return block;
    }

    public boolean hasVoted() {
        return voted;
    }

    public void markAsVoted() {
        if (voted) {
            throw new IllegalStateException("This student has already voted.");
        }
        voted = true;
    }

    @Override
    public String getDescription() {
        return "Year " + year + " Block " + block + " BSIT";
    }
}
