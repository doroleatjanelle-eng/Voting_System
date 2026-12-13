public class PositionFactory {
    static Position create(int id, String title) {
        if (title.startsWith(RepresentativePosition.PREFIX)) {
            
            String program = title.substring(RepresentativePosition.PREFIX.length());
            return new RepresentativePosition(id, program);
        }
        return new GeneralPosition(id, title);
    }
}
