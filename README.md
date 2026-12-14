# Supreme Student Council Voting System

A local, browser-based voting system for a student council election. The Java server serves separate student and administrator pages. Students can sign in, vote or abstain, and view published results. Administrators can prepare the election, control voting, and monitor aggregate participation.

The project uses Java, the JDK's built-in HTTP server, and a plain HTML/CSS/JavaScript frontend. It has no external libraries or build tool requirements.

## Requirements

- JDK 11 or newer, including `javac`
- A modern web browser
- Ports `8080` and `8081` available on the local computer

## Run locally

Run these commands from the `Voting_System_Project` folder.

### Windows PowerShell

```powershell
.\run.bat
```

### macOS or Linux

```sh
./run.sh
```

The script compiles the Java files into `out/` and starts the local server. Keep the terminal open while using the site. Press `Ctrl+C` to stop it.

Open either page in your browser:

- Student voting page: <http://localhost:8080>
- Administrator page: <http://localhost:8081>

Both pages run on the local computer only.

## Demo sign-in

The project includes sample accounts in `data/students.csv` and `data/admins.csv`.

- Student number: `202601232`
- Student password: `DLPNXVRJ`
- Administrator PIN: `1234`

These are demonstration credentials. Student passwords and the administrator PIN are stored in the CSV files as plain text.

## Student flow

1. Sign in with a student number and password.
2. Choose to vote or abstain.
3. If voting, choose candidates on the eligible ballot and review the selections.
4. Confirm the ballot. A student may participate only once in an election.

General positions allow one selection. Representative positions allow up to two candidates and are shown only to students in the matching program. Unselected positions are left blank. Abstaining records participation without selecting candidates.

## Administrator flow

1. Sign in with the administrator PIN.
2. Set the election title, voting window, positions, and candidates.
3. Open voting and monitor participation totals.
4. Close voting to publish the results.
5. Reset the election when preparing for another election. Reset clears participation statuses and candidate vote counts.

The administrator page shows aggregate turnout and participation totals. Final results include candidate totals and turnout breakdowns by year/block and program. An election is recognized when at least 50% of eligible students participate.

## Data storage

The app loads and saves its records in the `data/` folder:

- `students.csv` - student records and voting status
- `admins.csv` - administrator records
- `election.csv` - election title, schedule, and status
- `positions.csv` - positions in the election
- `candidates.csv` - candidates and vote totals

Changes are saved as the election runs and loaded the next time it starts. Keep the original CSV headers and columns. If a required file is missing or damaged, the app prints a message explaining which file needs attention.

## Run tests

### Windows PowerShell

```powershell
.\run_tests.bat
```

### macOS or Linux

```sh
./run_tests.sh
```

The tests use temporary copies of the CSV files, so they do not change the election data in `data/`.

## Project files

```text
Voting_System_Project/
|-- data/                     Sample CSV records
|-- docs/                     UML diagrams and test notes
|-- out/                      Compiled Java classes
|-- Voting_System.html        Student and administrator web interface
|-- VotingSystem.java         Main application entry point
|-- Handler.java              HTTP routes and sessions
|-- Election.java             Election rules and CSV persistence
|-- Student.java              Student identity and voting status
|-- Position.java             Position base type
|-- GeneralPosition.java      General election position
|-- RepresentativePosition.java Program-specific representative position
|-- Candidate.java            Candidate and vote count
|-- VotingSystemTest.java     Project rule and flow tests
|-- run.bat / run.sh          Start the application
`-- run_tests.bat / run_tests.sh  Compile and run tests
```

See [UML_Diagrams.md](docs/UML_Diagrams.md) for the class, use-case, and sequence diagrams.

## Notes

- The server binds to the local computer and is intended for classroom demonstrations.
- CSV records and credentials are stored locally; the project does not use an external database or authentication provider.
- The candidate one-position rule is provided as an optional `CandidateLimitedElection` subclass and is demonstrated in the tests; the standard `VotingSystem` entry point uses `Election`.
