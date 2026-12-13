package wildliferescue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import wildliferescue.io.FileManager;
import wildliferescue.model.RescueIncident;
import wildliferescue.service.IncidentManager;

public class ConcurrencyTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private IncidentManager manager;

    @Before
    public void setUp() {
        manager = new IncidentManager(new FileManager(), new File(folder.getRoot(), "incidents.csv"),
                new File(folder.getRoot(), "teams.csv"));
    }

    @After
    public void tearDown() {
        manager.shutdown();
    }

    private RescueIncident birdOnRoad() throws Exception {
        return TestData.incident("BIRD", "INJURED", "ROAD", "Colombo", 1, true, "Animal carrier");
    }

    @Test
    public void reportsSubmittedTogetherGetDifferentIds() throws Exception {
        List<RescueIncident> reports = new ArrayList<RescueIncident>();
        for (int i = 0; i < 60; i++) {
            reports.add(birdOnRoad());
        }
        List<String> ids = manager.submitReports(reports);
        assertEquals(60, ids.size());
        assertEquals(60, new HashSet<String>(ids).size());
        assertEquals(60, manager.getAllIncidents().size());
    }

    @Test
    public void manyThreadsCannotOverfillATeam() throws Exception {
        manager.registerTeam(TestData.team("T1", "Colombo", "BIRD", 3));
        final List<String> ids = new ArrayList<String>();
        for (int i = 0; i < 20; i++) {
            ids.add(manager.addIncident(birdOnRoad()));
        }
        ExecutorService pool = Executors.newFixedThreadPool(10);
        final AtomicInteger accepted = new AtomicInteger();
        List<Callable<Void>> jobs = new ArrayList<Callable<Void>>();
        for (final String id : ids) {
            jobs.add(new Callable<Void>() {
                @Override
                public Void call() {
                    try {
                        manager.assignTeam(id, "T1");
                        accepted.incrementAndGet();
                    } catch (Exception e) {
                        // the team was already full
                    }
                    return null;
                }
            });
        }
        for (Future<Void> f : pool.invokeAll(jobs)) {
            f.get();
        }
        pool.shutdown();
        assertEquals(3, accepted.get());
        assertEquals(3, manager.getWorkload(manager.getTeam("T1")));
    }

    @Test
    public void savingFromManyThreadsLeavesAFileThatLoads() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Callable<String>> jobs = new ArrayList<Callable<String>>();
        for (int i = 0; i < 40; i++) {
            jobs.add(new Callable<String>() {
                @Override
                public String call() throws Exception {
                    return manager.addIncident(birdOnRoad());   // each call saves the files
                }
            });
        }
        for (Future<String> f : pool.invokeAll(jobs)) {
            f.get();
        }
        pool.shutdown();

        File folder2 = this.folder.newFolder("check");
        IncidentManager check = new IncidentManager(new FileManager(), new File(folder2, "i.csv"),
                new File(folder2, "t.csv"));
        try {
            List<String> errors = new ArrayList<String>();
            assertEquals(40, check.loadIncidents(new File(folder.getRoot(), "incidents.csv"), errors));
            assertTrue(errors.isEmpty());
        } finally {
            check.shutdown();
        }
    }

    @Test
    public void parallelTeamSearchAnswersForEveryPendingIncident() throws Exception {
        manager.registerTeam(TestData.team("T1", "Colombo", "BIRD", 5));
        for (int i = 0; i < 10; i++) {
            manager.addIncident(birdOnRoad());
        }
        List<String> lines = manager.searchTeamsForPending();
        assertEquals(10, lines.size());
        for (String line : lines) {
            assertTrue(line, line.endsWith("-> T1"));
        }
    }
}
