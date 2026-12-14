// Source code is decompiled from a .class file using FernFlower decompiler (from Intellij IDEA).
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

public class CandidateLimitedElection extends Election {
   private final Path dataFolder;

   CandidateLimitedElection(Path var1) throws IOException {
      super(var1);
      this.dataFolder = var1;
      this.validateStoredCandidates();
   }

   synchronized void saveSetup(String var1, String var2, String var3, List<Position> var4) {
      this.validateCandidates(var4);
      super.saveSetup(var1, var2, var3, var4);
   }

   private void validateCandidates(List<Position> var1) {
      HashSet var2 = new HashSet();

      for(Position var4 : var1) {
         for(Candidate var6 : var4.getCandidates()) {
            String var7 = var6.getName().toLowerCase(Locale.ROOT);
            if (!var2.add(var7)) {
               throw this.duplicateCandidate(var6.getName());
            }
         }
      }

   }

   private void validateStoredCandidates() throws IOException {
      HashSet var1 = new HashSet();

      for(String[] var3 : Csv.read(this.dataFolder.resolve("candidates.csv"))) {
         String var4 = var3[2].trim().toLowerCase(Locale.ROOT);
         if (!var1.add(var4)) {
            throw this.duplicateCandidate(var3[2]);
         }
      }

   }

   private IllegalArgumentException duplicateCandidate(String var1) {
      return new IllegalArgumentException("A candidate can run for only one position: " + var1);
   }

   public static void main(String[] var0) throws IOException {
      Path var1 = Files.createTempDirectory("candidate-position-rule");

      for(String var5 : new String[]{"students", "admins", "election", "positions", "candidates"}) {
         Files.copy(Path.of("data", var5 + ".csv"), var1.resolve(var5 + ".csv"));
      }

      CandidateLimitedElection var7 = new CandidateLimitedElection(var1);
      Position var8 = positionWithCandidate(1, "President", 1, "Jordan Lee");
      var7.saveSetup(var7.getTitle(), "2030-01-01T08:00", "2030-01-01T17:00", List.of(var8));
      System.out.println("Candidate may run for one position: accepted.");
      Position var9 = positionWithCandidate(2, "Secretary", 2, "jordan lee");

      try {
         var7.saveSetup(var7.getTitle(), "2030-01-01T08:00", "2030-01-01T17:00", List.of(var8, var9));
         throw new IllegalStateException("The duplicate candidacy should have been refused.");
      } catch (IllegalArgumentException var6) {
         System.out.println("Candidate in two positions: refused: " + var6.getMessage());
      }
   }

   private static Position positionWithCandidate(int var0, String var1, int var2, String var3) {
      GeneralPosition var4 = new GeneralPosition(var0, var1);
      ((Position)var4).addCandidate(new Candidate(var2, var3, var1, 0));
      return var4;
   }
}
