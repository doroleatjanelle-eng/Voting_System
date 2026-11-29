public class Election {
    private Student[] students = new Student[800];
    private Position[] positions = new Position[7];
    private boolean open = true;

     public Election() {
        positions[0] = new Position("President", "Sofia Reyes", "Jasmine De la Cruz", "Solane Dimagiba");
        positions[1] = new Position("Vice President", "Sharlyn Reyes", "Leo De la Cruz", "Glaiza Dimagiba");
        positions[2] = new Position("Secretary", "Janelle Wang", "Miguel Santos", "Andrea Cruz");
        positions[3] = new Position("Treasurer", "Mark Reyes", "John De la Cruz", "Liza Dimagiba");
        positions[4] = new Position("Auditor", "Hazel Reyes", "Ryan De la Cruz", "Kim Dimagiba");
        positions[5] = new Position("PIO", "Bea Reyes", "Paolo De la Cruz", "Rica Dimagiba");
        positions[6] = new Position("Business Manager", "Carlo Reyes", "Ken De la Cruz", "Joy Dimagiba");
        addSampleStudents();
    }

    private void addSampleStudents() {
        String[] firstNames = {"Maria", "Juan", "Ana", "Carlo", "Bea", "Paolo", "Kim", "Rica",
                "Mark", "Liza", "Joy", "Ken", "Dana", "Vince", "Hazel", "Ryan"};
        String[] lastNames = {"Santos", "Garcia", "Mendoza", "Bautista", "Ramos", "Torres",
                "Flores", "Aquino", "Castro", "Navarro", "Lopez", "Rivera"};

        for (int i = 0; i < students.length; i++) {
            String number = "2026-0" + (1232 + i);
            String name = firstNames[i % 16] + " " + lastNames[(i / 16) % 12];
            String email = "student" + i + "@example.com";
            int year = i / 200 + 1;

            String block = "B";
            if (i % 200 < 100) {
                block = "A";
            }

            if (number.equals("2026-01482")) {
                name = "Jessica Conda";
                email = "alexa.conda@gmail.com";
            }
            students[i] = new Student(number, name, email, year, block);
        }
    }

    public Student findStudent(String studentNumber) {
        for (Student student : students) {
            if (student.getStudentNumber().equals(studentNumber)) {
                return student;
            }
        }
        return null;
    }


    public Student[] getStudents() {
        return students.clone();
    }


    public Position[] getPositions() {
        return positions.clone();
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }
}
