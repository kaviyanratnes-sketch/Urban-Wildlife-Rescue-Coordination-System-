package wildliferescue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.NotFoundException;
import wildliferescue.exception.TeamUnavailableException;
import wildliferescue.io.FileManager;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.service.IncidentManager;

public class ManagerTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private IncidentManager manager;

    private IncidentManager newManager() {
        return new IncidentManager(new FileManager(), new File(folder.getRoot(), "incidents.csv"),
                new File(folder.getRoot(), "teams.csv"));
    }

    private RescueIncident birdOnRoad() throws Exception {
        return TestData.incident("BIRD", "INJURED", "ROAD", "Colombo", 1, true, "Animal carrier");
    }

    @Before
    public void setUp() {
        manager = newManager();
    }

    @After
    public void tearDown() {
        manager.shutdown();
    }

    @Test
    public void addIncidentGivesIdsInOrderAndPriority() throws Exception {
        RescueIncident first = birdOnRoad();
        assertEquals("INC-0001", manager.addIncident(first));
        assertEquals("INC-0002", manager.addIncident(birdOnRoad()));
        assertEquals(85, first.getPriorityScore());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, first.getStatus());
    }

    @Test
    public void assignTeamChangesStatusAndWorkload() throws Exception {
        RescueTeam team = TestData.team("T1", "Colombo", "BIRD", 2);
        manager.registerTeam(team);
        String id = manager.addIncident(birdOnRoad());
        manager.assignTeam(id, "T1");
        assertEquals(IncidentStatus.ASSIGNED, manager.getIncident(id).getStatus());
        assertEquals("T1", manager.getIncident(id).getAssignedTeamId());
        assertEquals(1, manager.getWorkload(team));
    }

    @Test
    public void teamThatDoesNotHandleTheAnimalIsRejected() throws Exception {
        manager.registerTeam(TestData.team("T2", "Colombo", "MAMMAL", 2));
        String id = manager.addIncident(birdOnRoad());
        try {
            manager.assignTeam(id, "T2");
            fail("should be rejected");
        } catch (InvalidInputException expected) {
            assertEquals(IncidentStatus.PENDING_ASSIGNMENT, manager.getIncident(id).getStatus());
        }
    }

    @Test(expected = InvalidInputException.class)
    public void teamWithoutTheEquipmentIsRejected() throws Exception {
        manager.registerTeam(TestData.team("T3", "Colombo", "BIRD", false, 2, "Net"));   // no animal carrier
        manager.assignTeam(manager.addIncident(birdOnRoad()), "T3");
    }

    @Test(expected = TeamUnavailableException.class)
    public void fullTeamIsRejected() throws Exception {
        manager.registerTeam(TestData.team("T1", "Colombo", "BIRD", 1));
        manager.assignTeam(manager.addIncident(birdOnRoad()), "T1");
        manager.assignTeam(manager.addIncident(birdOnRoad()), "T1");
    }

    @Test(expected = TeamUnavailableException.class)
    public void unavailableTeamIsRejected() throws Exception {
        manager.registerTeam(TestData.team("T1", "Colombo", "BIRD", true, 2, "Animal carrier"));
        manager.assignTeam(manager.addIncident(birdOnRoad()), "T1");
    }

    @Test(expected = InvalidInputException.class)
    public void incidentCannotBeAssignedTwice() throws Exception {
        manager.registerTeam(TestData.team("T1", "Colombo", "BIRD", 2));
        manager.registerTeam(TestData.team("T2", "Colombo", "BIRD", 2));
        String id = manager.addIncident(birdOnRoad());
        manager.assignTeam(id, "T1");
        manager.assignTeam(id, "T2");
    }

    @Test
    public void statusGoesInOrderAndCompletingFreesTheTeam() throws Exception {
        RescueTeam team = TestData.team("T1", "Colombo", "BIRD", 1);
        manager.registerTeam(team);
        String id = manager.addIncident(birdOnRoad());
        manager.assignTeam(id, "T1");
        try {
            manager.updateStatus(id, IncidentStatus.COMPLETED);   // skips IN_PROGRESS
            fail("skipping a step must fail");
        } catch (InvalidInputException expected) {
            assertEquals(IncidentStatus.ASSIGNED, manager.getIncident(id).getStatus());
        }
        manager.updateStatus(id, IncidentStatus.IN_PROGRESS);
        assertEquals(1, manager.getWorkload(team));
        manager.updateStatus(id, IncidentStatus.COMPLETED);
        assertEquals(0, manager.getWorkload(team));
        assertEquals("AVAILABLE", manager.getTeamStatus(team));
    }

    @Test
    public void suitableTeamsAreRankedSameAreaFirstThenLeastWork() throws Exception {
        manager.registerTeam(TestData.team("T1", "Kandy", "BIRD", 2));
        manager.registerTeam(TestData.team("T2", "Colombo", "BIRD", 2));
        manager.registerTeam(TestData.team("T3", "Colombo", "BIRD", 2));
        manager.registerTeam(TestData.team("T4", "Colombo", "MAMMAL", 2));                       // wrong animal
        manager.registerTeam(TestData.team("T5", "Colombo", "BIRD", true, 2, "Animal carrier")); // unavailable
        manager.assignTeam(manager.addIncident(birdOnRoad()), "T2");                              // T2 is busier now

        RescueIncident next = birdOnRoad();
        manager.addIncident(next);
        List<String> ids = new ArrayList<String>();
        for (RescueTeam t : manager.findSuitableTeams(next)) {
            ids.add(t.getTeamId());
        }
        assertEquals("[T3, T2, T1]", ids.toString());
    }

    @Test(expected = NotFoundException.class)
    public void unknownIncidentGivesNotFound() throws Exception {
        manager.getIncident("INC-9999");
    }

    @Test(expected = InvalidInputException.class)
    public void duplicateTeamIdIsRejected() throws Exception {
        manager.registerTeam(TestData.team("T1", "Colombo", "BIRD", 2));
        manager.registerTeam(TestData.team("T1", "Kandy", "BIRD", 3));
    }

    @Test
    public void dataIsSavedAndLoadedAgain() throws Exception {
        manager.registerTeam(TestData.team("T1", "Colombo", "BIRD", 2));
        String id = manager.addIncident(birdOnRoad());
        manager.assignTeam(id, "T1");

        IncidentManager second = newManager();
        try {
            List<String> errors = new ArrayList<String>();
            assertEquals(1, second.loadTeams(new File(folder.getRoot(), "teams.csv"), errors));
            assertEquals(1, second.loadIncidents(new File(folder.getRoot(), "incidents.csv"), errors));
            assertTrue(errors.isEmpty());
            assertEquals(IncidentStatus.ASSIGNED, second.getIncident(id).getStatus());
            assertEquals(1, second.getWorkload(second.getTeam("T1")));
            assertEquals("INC-0002", second.addIncident(birdOnRoad()));   // the counter carries on
        } finally {
            second.shutdown();
        }
    }
}
