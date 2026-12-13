public class GeneralPosition extends Position {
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
