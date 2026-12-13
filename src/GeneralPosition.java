public abstract class Screen {
    private Input input;
    private Election election;

    public Screen(Input input, Election election) {
        this.input = input;
        this.election = election;
    }

    protected Input getInput() {
        return input;
    }

    protected Election getElection() {
        return election;
    }

    public abstract void show();

    protected double percent(int part, int total) {
        if (total == 0) {
            return 0;
        }
        return Math.round(part * 1000.0 / total) / 10.0;
    }
}

