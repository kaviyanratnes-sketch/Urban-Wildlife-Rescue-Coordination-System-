package wildliferescue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import wildliferescue.exception.FileHandlingException;
import wildliferescue.io.FileManager;
import wildliferescue.model.Animal;
import wildliferescue.model.Condition;
import wildliferescue.model.Environment;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;

/** Tests the CSV files. Run from the project folder so the data folder is found. */
public class FileManagerTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private FileManager files = new FileManager();

    private static final String TEAM_HEADER = "teamId,baseArea,members,categories,skills,equipment,status,maxIncidents\n";

    private File write(String name, String text) throws Exception {
        File file = new File(folder.getRoot(), name);
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return file;
    }

    @Test
    public void sampleFilesLoadWithoutErrors() throws Exception {
        List<String> errors = new ArrayList<String>();
        assertEquals(6, files.readTeams(new File("data/teams.csv"), errors).size());
        assertEquals(8, files.readIncidents(new File("data/incidents.csv"), errors).size());
        assertTrue(errors.toString(), errors.isEmpty());
    }

    @Test
    public void badRowsAreSkippedAndGoodRowsAreKept() throws Exception {
        String text = TEAM_HEADER
                + "T1,Colombo,Amal:Leader,BIRD,BIRD_HANDLING,Net,AVAILABLE,2\n"
                + "T2,Colombo,,BIRD,BIRD_HANDLING,Net,AVAILABLE,2\n"            // no members
                + "T3,Colombo,Amal:Leader,FISH,BIRD_HANDLING,Net,AVAILABLE,2\n" // wrong animal type
                + "T4,Colombo,Amal:Leader,BIRD,BIRD_HANDLING,Net,AVAILABLE,many\n" // not a number
                + "T5,Colombo\n";                                               // too few columns
        List<String> errors = new ArrayList<String>();
        List<RescueTeam> teams = files.readTeams(write("t.csv", text), errors);
        assertEquals(1, teams.size());
        assertEquals(4, errors.size());
        assertTrue(errors.get(0).startsWith("Line 3"));
    }

    @Test
    public void badIncidentRowsAreSkipped() throws Exception {
        String head = "incidentId,animalType,species,condition,address,area,environment,animalCount,immediateDanger,"
                + "specialRequirements,reporterName,reporterPhone,reporterEmail,reportedAt,priorityScore,"
                + "priorityLevel,status,assignedTeamId\n";
        String good = "INC-1,BIRD,Crow,INJURED,Addr,Colombo,ROAD,1,YES,,Amal,0771234567,,2026-11-20T08:15:00,,,PENDING_ASSIGNMENT,";
        String text = head + good + "\n"
                + good.replace("BIRD", "FISH") + "\n"
                + good.replace("ROAD", "MOON") + "\n"
                + good.replace("YES", "MAYBE") + "\n"
                + good.replace("0771234567", "12") + "\n"
                + good.replace("2026-11-20T08:15:00", "yesterday") + "\n"
                + good.replace("PENDING_ASSIGNMENT,", "ASSIGNED,") + "\n";   // assigned but no team
        List<String> errors = new ArrayList<String>();
        assertEquals(1, files.readIncidents(write("i.csv", text), errors).size());
        assertEquals(errors.toString(), 6, errors.size());
    }

    @Test(expected = FileHandlingException.class)
    public void missingFileGivesAnException() throws Exception {
        files.readTeams(new File(folder.getRoot(), "nothing.csv"), new ArrayList<String>());
    }

    @Test(expected = FileHandlingException.class)
    public void wrongHeaderGivesAnException() throws Exception {
        files.readTeams(write("t.csv", "id,area\nT1,Colombo\n"), new ArrayList<String>());
    }

    @Test
    public void windowsLineEndingsAndBlankLinesAreFine() throws Exception {
        String text = TEAM_HEADER.replace("\n", "\r\n") + "\r\n"
                + "T1,Colombo,Amal:Leader,BIRD,BIRD_HANDLING,Net,AVAILABLE,2\r\n";
        List<String> errors = new ArrayList<String>();
        assertEquals(1, files.readTeams(write("t.csv", text), errors).size());
        assertTrue(errors.isEmpty());
    }

    @Test
    public void commasAndQuotesSurviveSavingAndLoading() throws Exception {
        RescueIncident incident = new RescueIncident(Animal.createAnimal("BIRD", "Crow, \"black\""),
                Condition.fromText("INJURED"), "Galle Road, Bambalapitiya", "Colombo", Environment.fromText("ROAD"),
                2, false, Arrays.asList("Net", "Animal carrier"), new Reporter("Amal, Jr.", "0771234567", ""));
        incident.setId("INC-0001");
        File file = new File(folder.getRoot(), "out.csv");
        files.writeIncidents(file, Arrays.asList(incident));

        List<String> errors = new ArrayList<String>();
        RescueIncident back = files.readIncidents(file, errors).get(0);
        assertTrue(errors.isEmpty());
        assertEquals("Crow, \"black\"", back.getAnimal().getSpecies());
        assertEquals("Galle Road, Bambalapitiya", back.getAddress());
        assertEquals("Amal, Jr.", back.getReporter().getName());
        assertEquals(Arrays.asList("Net", "Animal carrier"), back.getEquipment());
    }

    @Test
    public void noTemporaryFileIsLeftAfterSaving() throws Exception {
        files.writeTeams(new File(folder.getRoot(), "teams.csv"), new ArrayList<RescueTeam>());
        File[] temps = folder.getRoot().listFiles((dir, name) -> name.endsWith(".tmp"));
        assertEquals(0, temps.length);
    }

    @Test
    public void failedSaveKeepsTheOldFile() throws Exception {
        File old = write("keep.txt", "original");
        File blocked = new File(folder.getRoot(), "blocked");
        new File(blocked, "inside").mkdirs();   // a folder with this name cannot be replaced by a file
        try {
            files.writeText(blocked, "new text");
            assertFalse("should have failed", true);
        } catch (FileHandlingException expected) {
            // correct
        }
        assertEquals("original", new String(Files.readAllBytes(old.toPath()), StandardCharsets.UTF_8));
    }
}
