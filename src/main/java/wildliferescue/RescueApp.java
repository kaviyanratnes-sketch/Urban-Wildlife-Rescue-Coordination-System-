package wildliferescue;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import wildliferescue.exception.FileHandlingException;
import wildliferescue.io.FileManager;
import wildliferescue.service.IncidentManager;
import wildliferescue.ui.ConsoleUI;
import wildliferescue.util.AppLogger;

/** Run this class to start the program. */
public class RescueApp {

    public static void main(String[] args) {
        File dataFolder = findDataFolder(args);
        System.out.println("Data folder: " + dataFolder.getAbsolutePath());

        File teamsFile = new File(dataFolder, "teams.csv");
        File incidentsFile = new File(dataFolder, "incidents.csv");
        IncidentManager manager = new IncidentManager(new FileManager(), incidentsFile, teamsFile);
        AppLogger.getLogger().info("Program started, data folder " + dataFolder.getAbsolutePath());

        // the teams must be loaded first because the incidents refer to them
        loadFile(manager, teamsFile, true);
        loadFile(manager, incidentsFile, false);

        try {
            new ConsoleUI(manager, dataFolder).run();
        } finally {
            manager.shutdown();
            AppLogger.getLogger().info("Program stopped");
        }
    }

    // Finds the folder that holds teams.csv and incidents.csv.
    // 1. a folder given on the command line, 2. "data" in the folder the program was started from,
    // 3. "data" in the parent folders (IDEs often start the program inside src/ or out/).
    private static File findDataFolder(String[] args) {
        if (args.length > 0) {
            return new File(args[0]);
        }
        File current = new File("").getAbsoluteFile();
        for (int level = 0; level < 4 && current != null; level++) {
            File candidate = new File(current, "data");
            if (new File(candidate, "teams.csv").exists() || new File(candidate, "incidents.csv").exists()) {
                return candidate;
            }
            current = current.getParentFile();
        }
        // nothing found: ask the user, or use a new "data" folder next to where we were started
        System.out.println("Could not find a data folder with teams.csv and incidents.csv.");
        System.out.println("Started in: " + new File("").getAbsolutePath());
        System.out.print("Type the path of your data folder, or press Enter to start empty: ");
        Scanner scanner = new Scanner(System.in);
        if (scanner.hasNextLine()) {
            String typed = scanner.nextLine().trim();
            if (!typed.isEmpty()) {
                return new File(typed);
            }
        }
        return new File("data");
    }

    private static void loadFile(IncidentManager manager, File file, boolean isTeams) {
        List<String> errors = new ArrayList<String>();
        try {
            int loaded;
            if (isTeams) {
                loaded = manager.loadTeams(file, errors);
            } else {
                loaded = manager.loadIncidents(file, errors);
            }
            System.out.println("Loaded " + loaded + " row(s) from " + file.getName()
                    + (errors.isEmpty() ? "" : ", skipped " + errors.size()));
            for (String error : errors) {
                System.out.println("  skipped: " + error);
            }
        } catch (FileHandlingException e) {
            System.out.println("Could not load " + file.getName() + ": " + e.getMessage());
        }
    }
}
