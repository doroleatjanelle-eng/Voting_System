public class RepresentativePosition extends Position {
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
