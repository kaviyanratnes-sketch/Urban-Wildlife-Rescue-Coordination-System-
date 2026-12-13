package wildliferescue.ui;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.RescueException;
import wildliferescue.model.Animal;
import wildliferescue.model.Condition;
import wildliferescue.model.Environment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.Role;
import wildliferescue.model.TeamMember;
import wildliferescue.service.AccessControl;
import wildliferescue.service.IncidentManager;

/** The text menu. Every answer is checked, and the question is asked again until the answer is valid. */
public class ConsoleUI {

    // thrown when there is no more input (Ctrl+D), so the program can stop cleanly
    private static class InputEndedException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private IncidentManager manager;
    private File dataFolder;
    private Scanner scanner = new Scanner(System.in);
    private AccessControl accessControl = new AccessControl();
    private Role role;          // who is using the program now
    private String teamId = ""; // the team ID when the role is RESCUE_TEAM

    public ConsoleUI(IncidentManager manager, File dataFolder) {
        this.manager = manager;
        this.dataFolder = dataFolder;
    }

    public void run() {
        System.out.println("=== Urban Wildlife Rescue Coordination System ===");
        try {
            while (chooseRole()) {
                boolean loggedIn = true;
                while (loggedIn) {
                    showMenu();
                    String choice = readLine("Choose an option");
                    try {
                        loggedIn = handleChoice(choice);
                    } catch (RescueException e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                    if (manager.hasSaveFailed()) {
                        System.out.println("WARNING: the data files could not be saved. Your changes are only in memory.");
                    }
                }
            }
            System.out.println("Goodbye.");
        } catch (InputEndedException e) {
            System.out.println();
            System.out.println("Input ended. Goodbye.");
        }
    }

    // asks who is using the program; returns false when the user chooses Exit
    private boolean chooseRole() {
        while (true) {
            System.out.println();
            System.out.println("Who are you?");
            System.out.println(" 1. Reporter");
            System.out.println(" 2. Rescue Coordinator (PIN needed)");
            System.out.println(" 3. Rescue Team (team ID needed)");
            System.out.println(" 0. Exit");
            int pick = readNumber("Choose your role", 0, 3);
            if (pick == 0) {
                return false;
            }
            if (pick == 1) {
                role = Role.REPORTER;
                return true;
            }
            if (pick == 2 && askForPin()) {
                role = Role.COORDINATOR;
                return true;
            }
            if (pick == 3 && askForTeamId()) {
                role = Role.RESCUE_TEAM;
                return true;
            }
        }
    }

    // the coordinator has three tries to type the 4-digit PIN
    private boolean askForPin() {
        int attempts = 0;
        while (attempts < AccessControl.MAX_ATTEMPTS) {
            String pin = readLine("Enter the 4-digit PIN");
            try {
                AccessControl.checkFormat(pin);
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
                continue;   // a badly typed PIN does not use up a try
            }
            if (accessControl.isCorrect(pin)) {
                return true;
            }
            attempts++;
            System.out.println("Wrong PIN (" + attempts + " of " + AccessControl.MAX_ATTEMPTS + ").");
        }
        System.out.println("Too many wrong tries. Going back to the role menu.");
        return false;
    }

    // a rescue team must give a team ID that exists
    private boolean askForTeamId() {
        while (true) {
            String id = readLine("Your team ID (press Enter to go back)");
            if (id.isEmpty()) {
                return false;
            }
            try {
                teamId = manager.getTeam(id).getTeamId();
                return true;
            } catch (RescueException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private void showMenu() {
        String[] names = {"Log out", "Report an incident", "View an incident", "List pending incidents",
            "List all incidents", "Register a rescue team", "List teams", "Find and assign a team",
            "Update incident status", "Save a summary report", "Load a CSV file", "Concurrent demo"};
        System.out.println();
        System.out.println("--- " + role.getTitle() + (role == Role.RESCUE_TEAM ? " " + teamId : "") + " ---");
        for (int option = 1; option < names.length; option++) {
            if (role.canUse(option)) {
                System.out.printf("%2d. %s%n", option, names[option]);
            }
        }
        System.out.printf("%2d. %s%n", 0, names[0]);
    }

    // returns false when the user logs out
    private boolean handleChoice(String choice) throws RescueException {
        int option;
        try {
            option = Integer.parseInt(choice);
        } catch (NumberFormatException e) {
            System.out.println("Invalid choice '" + choice + "'. Please enter a number from the menu.");
            return true;
        }
        if (option < 0 || option > 11) {
            System.out.println("Invalid choice '" + choice + "'. Please enter a number from the menu.");
            return true;
        }
        if (!role.canUse(option)) {
            System.out.println("Option " + option + " is not available for the " + role.getTitle() + ".");
            return true;
        }
        if (option == 1) {
            reportIncident();
        } else if (option == 2) {
            viewIncident();
        } else if (option == 3) {
            printIncidents(manager.getPendingIncidents());
        } else if (option == 4) {
            printIncidents(manager.getAllIncidents());
        } else if (option == 5) {
            registerTeam();
        } else if (option == 6) {
            listTeams();
        } else if (option == 7) {
            assignTeam();
        } else if (option == 8) {
            updateStatus();
        } else if (option == 9) {
            saveReport();
        } else if (option == 10) {
            loadCsv();
        } else if (option == 11) {
            concurrentDemo();
        } else {
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------ menu actions

    private void reportIncident() throws RescueException {
        System.out.println("--- Report an incident ---");

        String type = null;
        while (type == null) {
            String text = readLine("Animal type (BIRD, REPTILE, MAMMAL)");
            try {
                Animal.createAnimal(text, "");   // only to check the type
                type = text;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        }
        String species = readLine("Species (press Enter if you do not know)");
        Animal animal = Animal.createAnimal(type, species);

        Condition condition = null;
        while (condition == null) {
            try {
                condition = Condition.fromText(readLine("Condition (INJURED, TRAPPED, ABANDONED, DISPLACED)"));
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        }
        String address = readRequired("Address");
        String area = readRequired("Area (city or district)");

        Environment environment = null;
        while (environment == null) {
            try {
                environment = Environment.fromText(readLine("Environment (ROAD, ROOFTOP, WATER, RESIDENTIAL, PARK)"));
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        }
        int count = readNumber("Number of animals", 1, 1000);
        boolean danger = readYesNo("Is the animal in immediate danger?");
        List<String> equipment = splitCommas(readLine("Special equipment needed, separated by commas (Enter for none)"));

        String name = readRequired("Your name");
        String phone = null;
        while (phone == null) {
            String text = readLine("Your phone number");
            try {
                Reporter.checkPhone(text);
                phone = text;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        }
        String email = null;
        while (email == null) {
            String text = readLine("Your email (Enter to skip)");
            try {
                Reporter.checkEmail(text);
                email = text;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
            }
        }

        Reporter reporter = new Reporter(name, phone, email);
        RescueIncident incident = new RescueIncident(animal, condition, address, area, environment, count,
                danger, equipment, reporter);
        String id = manager.addIncident(incident);
        System.out.println("Report received. Incident " + id + ", priority " + incident.getPriorityLevel()
                + " (score " + incident.getPriorityScore() + ").");
        System.out.println("Advice: " + animal.getAdvice());
    }

    // the incidents assigned to the logged-in rescue team
    private List<RescueIncident> myIncidents() {
        List<RescueIncident> mine = new ArrayList<RescueIncident>();
        for (RescueIncident i : manager.getAllIncidents()) {
            if (i.getAssignedTeamId().equalsIgnoreCase(teamId)) {
                mine.add(i);
            }
        }
        return mine;
    }

    // a rescue team may only open its own incidents
    private RescueIncident askForOwnIncident() throws RescueException {
        RescueIncident i = manager.getIncident(readRequired("Incident ID"));
        if (!i.getAssignedTeamId().equalsIgnoreCase(teamId)) {
            throw new InvalidInputException(i.getId() + " is not assigned to team " + teamId);
        }
        return i;
    }

    private void viewIncident() throws RescueException {
        RescueIncident i;
        if (role == Role.RESCUE_TEAM) {
            List<RescueIncident> mine = myIncidents();
            if (mine.isEmpty()) {
                System.out.println("No incidents are assigned to team " + teamId + ".");
                return;
            }
            System.out.println("Incidents assigned to team " + teamId + ":");
            printIncidents(mine);
            i = askForOwnIncident();
        } else {
            i = manager.getIncident(readRequired("Incident ID"));
        }
        System.out.println("Incident    : " + i.getId());
        System.out.println("Animal      : " + i.getAnimal().getCategory() + " - " + i.getAnimal().getSpecies()
                + " x" + i.getAnimalCount() + " (" + i.getCondition() + ")");
        System.out.println("Location    : " + i.getAddress() + ", " + i.getArea() + " [" + i.getEnvironment() + "]");
        System.out.println("Danger      : " + (i.isImmediateDanger() ? "YES" : "NO"));
        System.out.println("Equipment   : " + (i.getEquipment().isEmpty() ? "none" : i.getEquipment().toString()));
        System.out.println("Priority    : " + i.getPriorityLevel() + " (" + i.getPriorityScore() + ")");
        System.out.println("Status      : " + i.getStatus()
                + (i.getAssignedTeamId().isEmpty() ? "" : ", team " + i.getAssignedTeamId()));
        System.out.println(i.getReporter().getRole() + "    : " + i.getReporter().getName() + ", "
                + i.getReporter().getPhone());
        System.out.println("Reported at : " + i.getReportedAt());
    }

    private void printIncidents(List<RescueIncident> list) {
        if (list.isEmpty()) {
            System.out.println("No incidents to show.");
            return;
        }
        System.out.printf("%-9s %-9s %-16s %-12s %-13s %-19s %s%n",
                "ID", "TYPE", "SPECIES", "AREA", "PRIORITY", "STATUS", "TEAM");
        for (RescueIncident i : list) {
            System.out.printf("%-9s %-9s %-16s %-12s %-13s %-19s %s%n", i.getId(), i.getAnimal().getCategory(),
                    shorten(i.getAnimal().getSpecies(), 16), shorten(i.getArea(), 12),
                    i.getPriorityLevel() + " " + i.getPriorityScore(), i.getStatus(), i.getAssignedTeamId());
        }
    }

    private void listTeams() {
        List<RescueTeam> teams = manager.getTeams();
        if (teams.isEmpty()) {
            System.out.println("No teams registered.");
            return;
        }
        System.out.printf("%-7s %-12s %-12s %-6s %s%n", "ID", "AREA", "STATUS", "LOAD", "HANDLES");
        for (RescueTeam t : teams) {
            System.out.printf("%-7s %-12s %-12s %-6s %s%n", t.getTeamId(), shorten(t.getBaseArea(), 12),
                    manager.getTeamStatus(t), manager.getWorkload(t) + "/" + t.getMaxIncidents(), t.getCategories());
        }
    }

    private void registerTeam() throws RescueException {
        System.out.println("--- Register a rescue team ---");
        String id = readRequired("Team ID");
        String area = readRequired("Base area");

        List<TeamMember> members = new ArrayList<TeamMember>();
        for (String text : splitCommas(readRequired("Members as Name:Speciality, separated by commas"))) {
            int colon = text.indexOf(':');
            if (colon < 0) {
                members.add(new TeamMember(text, ""));
            } else {
                members.add(new TeamMember(text.substring(0, colon), text.substring(colon + 1)));
            }
        }

        List<String> categories = null;
        List<String> skills = new ArrayList<String>();
        while (categories == null) {
            List<String> typed = splitCommas(readRequired("Animal types handled, separated by commas (BIRD, REPTILE, MAMMAL)"));
            try {
                for (String type : typed) {
                    Animal animal = Animal.createAnimal(type, "");
                    skills.add(animal.getRequiredSkill());   // a team that handles birds has BIRD_HANDLING
                }
                categories = typed;
            } catch (InvalidInputException e) {
                System.out.println(e.getMessage());
                skills.clear();
            }
        }
        for (String skill : splitCommas(readLine("Extra skills, for example HEIGHT_RESCUE, WATER_RESCUE (Enter for none)"))) {
            skills.add(skill.replace(' ', '_'));
        }
        List<String> equipment = splitCommas(readLine("Equipment, separated by commas (Enter for none)"));
        int max = readNumber("Maximum incidents at the same time", 1, 20);

        manager.registerTeam(new RescueTeam(id, area, members, categories, skills, equipment, false, max));
        System.out.println("Team " + id + " registered.");
    }

    private void assignTeam() throws RescueException {
        RescueIncident incident = manager.getIncident(readRequired("Incident ID"));
        System.out.println(incident.getId() + " " + incident.getAnimal().getCategory() + " in "
                + incident.getArea() + ", " + incident.getStatus());
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            System.out.println("Only incidents that are waiting for a team can be assigned. "
                    + incident.getId() + " is already " + incident.getStatus() + ".");
            return;
        }
        List<RescueTeam> teams = manager.findSuitableTeams(incident);
        if (teams.isEmpty()) {
            System.out.println("No suitable team is available. The incident stays as it is.");
            return;
        }
        for (int n = 0; n < teams.size(); n++) {
            RescueTeam t = teams.get(n);
            String note = t.getBaseArea().equalsIgnoreCase(incident.getArea()) ? " - same area" : "";
            System.out.println(" " + (n + 1) + ". " + t.getTeamId() + " (" + t.getBaseArea() + ", load "
                    + manager.getWorkload(t) + "/" + t.getMaxIncidents() + ")" + note);
        }
        int pick = readNumber("Choose a team number (0 to cancel)", 0, teams.size());
        if (pick == 0) {
            System.out.println("Cancelled.");
            return;
        }
        String teamId = teams.get(pick - 1).getTeamId();
        manager.assignTeam(incident.getId(), teamId);
        System.out.println("Team " + teamId + " assigned to " + incident.getId() + ".");
    }

    // a rescue team moves its own incident to the next step
    private void updateStatus() throws RescueException {
        List<RescueIncident> mine = myIncidents();
        if (mine.isEmpty()) {
            System.out.println("No incidents are assigned to team " + teamId + ".");
            return;
        }
        System.out.println("Incidents assigned to team " + teamId + ":");
        printIncidents(mine);
        RescueIncident incident = askForOwnIncident();
        IncidentStatus next = incident.getStatus().next();
        if (next == null) {
            System.out.println(incident.getId() + " is already COMPLETED.");
            return;
        }
        System.out.println("Current status: " + incident.getStatus());
        if (!readYesNo("Change it to " + next)) {
            System.out.println("Cancelled.");
            return;
        }
        manager.updateStatus(incident.getId(), next);
        System.out.println(incident.getId() + " is now " + next + ".");
    }

    private void saveReport() throws RescueException {
        File file = new File(dataFolder, "report.txt");
        manager.saveReport(file);
        System.out.println(manager.buildReport());
        System.out.println("Saved to " + file.getAbsolutePath());
    }

    private void loadCsv() throws RescueException {
        int kind = readNumber("Load 1 = teams file, 2 = incidents file (0 to cancel)", 0, 2);
        if (kind == 0) {
            return;
        }
        File file = new File(readRequired("Path of the CSV file"));
        List<String> errors = new ArrayList<String>();
        int loaded;
        if (kind == 1) {
            loaded = manager.loadTeams(file, errors);
        } else {
            loaded = manager.loadIncidents(file, errors);
        }
        System.out.println("Loaded " + loaded + " row(s), skipped " + errors.size() + ".");
        for (String error : errors) {
            System.out.println("  " + error);
        }
        manager.saveAll();
    }

    // shows the worker threads: four reports are registered at the same time
    private void concurrentDemo() {
        System.out.println("Registering 4 demo reports on worker threads (one is wrong on purpose)...");
        String[][] demo = {
            {"BIRD", "Owl", "INJURED", "Galle Road", "Colombo", "ROAD"},
            {"MAMMAL", "Monkey", "TRAPPED", "Temple Street", "Kandy", "ROOFTOP"},
            {"REPTILE", "Cobra", "DISPLACED", "Lake Drive", "Galle", "RESIDENTIAL"},
            {"BIRD", "Heron", "INJURED", "", "Colombo", "WATER"}   // no address
        };
        List<RescueIncident> reports = new ArrayList<RescueIncident>();
        for (String[] d : demo) {
            try {
                Reporter reporter = new Reporter("Demo Reporter", "0771234567", "");
                reports.add(new RescueIncident(Animal.createAnimal(d[0], d[1]), Condition.fromText(d[2]), d[3],
                        d[4], Environment.fromText(d[5]), 1, true, new ArrayList<String>(), reporter));
            } catch (RescueException e) {
                System.out.println("Rejected " + d[1] + ": " + e.getMessage());
            }
        }
        System.out.println("Accepted: " + manager.submitReports(reports));
        System.out.println("Suitable teams for the pending incidents (searched in parallel):");
        for (String line : manager.searchTeamsForPending()) {
            System.out.println("  " + line);
        }
    }

    // ------------------------------------------------------------ reading input

    private String readLine(String prompt) {
        System.out.print(prompt + ": ");
        if (!scanner.hasNextLine()) {
            throw new InputEndedException();
        }
        return scanner.nextLine().trim();
    }

    private String readRequired(String prompt) {
        String text = readLine(prompt);
        while (text.isEmpty()) {
            System.out.println("This cannot be empty.");
            text = readLine(prompt);
        }
        return text;
    }

    private int readNumber(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt + " [" + min + "-" + max + "]");
            try {
                int number = Integer.parseInt(text);
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException e) {
                // fall through to the message below
            }
            System.out.println("Please enter a whole number from " + min + " to " + max + ".");
        }
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            String text = readLine(prompt + " (y/n)").toLowerCase();
            if (text.equals("y") || text.equals("yes")) {
                return true;
            }
            if (text.equals("n") || text.equals("no")) {
                return false;
            }
            System.out.println("Please answer y or n.");
        }
    }

    // "a, b, c" becomes a list of three items
    private List<String> splitCommas(String text) {
        List<String> items = new ArrayList<String>();
        for (String part : text.split(",")) {
            if (!part.trim().isEmpty()) {
                items.add(part.trim());
            }
        }
        return items;
    }

    private String shorten(String text, int max) {
        if (text.length() <= max) {
            return text;
        }
        return text.substring(0, max - 1) + ".";
    }
}
