package wildliferescue.service;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import wildliferescue.exception.FileHandlingException;
import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.NotFoundException;
import wildliferescue.exception.RescueException;
import wildliferescue.exception.TeamUnavailableException;
import wildliferescue.io.FileManager;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.util.AppLogger;

/**
 * The main coordinator. It keeps all the incidents and teams, applies the rules
 * (assigning, status changes) and saves everything to the CSV files.
 * The methods that change data are synchronized so two threads cannot change it at the same time.
 */
public class IncidentManager {

    private static Logger log = AppLogger.getLogger();

    private List<RescueIncident> incidents = new ArrayList<RescueIncident>();
    private List<RescueTeam> teams = new ArrayList<RescueTeam>();
    private int lastNumber = 0;   // the number in the last incident ID, for example 7 for INC-0007
    private boolean saveFailed = false;

    private FileManager fileManager;
    private File incidentsFile;
    private File teamsFile;
    private PriorityCalculator calculator = new PriorityCalculator();
    private ExecutorService workers = Executors.newFixedThreadPool(4);

    public IncidentManager(FileManager fileManager, File incidentsFile, File teamsFile) {
        this.fileManager = fileManager;
        this.incidentsFile = incidentsFile;
        this.teamsFile = teamsFile;
    }

    // ------------------------------------------------------------ loading

    // reads teams from a CSV file; rows that cannot be read are described in errors
    public synchronized int loadTeams(File file, List<String> errors) throws FileHandlingException {
        List<RescueTeam> loaded = fileManager.readTeams(file, errors);
        int count = 0;
        for (RescueTeam team : loaded) {
            if (findTeam(team.getTeamId()) != null) {
                errors.add("Team " + team.getTeamId() + " already exists, skipped");
            } else {
                teams.add(team);
                count++;
            }
        }
        log.info("Loaded " + count + " teams from " + file.getPath());
        return count;
    }

    public synchronized int loadIncidents(File file, List<String> errors) throws FileHandlingException {
        List<RescueIncident> loaded = fileManager.readIncidents(file, errors);
        int count = 0;
        for (RescueIncident incident : loaded) {
            if (findIncident(incident.getId()) != null) {
                errors.add("Incident " + incident.getId() + " already exists, skipped");
                continue;
            }
            calculator.assess(incident);
            incidents.add(incident);
            count++;
            // keep the ID counter ahead of the loaded IDs so new IDs are never repeated
            String id = incident.getId();
            if (id.startsWith("INC-")) {
                try {
                    int number = Integer.parseInt(id.substring(4));
                    if (number > lastNumber) {
                        lastNumber = number;
                    }
                } catch (NumberFormatException e) {
                    // an ID in another format does not change the counter
                }
            }
        }
        log.info("Loaded " + count + " incidents from " + file.getPath());
        return count;
    }

    // ------------------------------------------------------------ incidents

    // gives the incident an ID and a priority and stores it, without saving the files
    public synchronized String addIncidentWithoutSaving(RescueIncident incident) {
        lastNumber++;
        incident.setId(String.format("INC-%04d", lastNumber));
        calculator.assess(incident);
        incidents.add(incident);
        log.info("New incident " + incident.getId() + ", priority " + incident.getPriorityLevel());
        return incident.getId();
    }

    public String addIncident(RescueIncident incident) {
        String id = addIncidentWithoutSaving(incident);
        autoSave();
        return id;
    }

    public synchronized RescueIncident getIncident(String id) throws NotFoundException {
        RescueIncident incident = findIncident(id);
        if (incident == null) {
            throw new NotFoundException("Incident not found: " + id);
        }
        return incident;
    }

    private RescueIncident findIncident(String id) {
        for (RescueIncident incident : incidents) {
            if (incident.getId().equalsIgnoreCase(id.trim())) {
                return incident;
            }
        }
        return null;
    }

    // all incidents, most urgent first
    public synchronized List<RescueIncident> getAllIncidents() {
        List<RescueIncident> copy = new ArrayList<RescueIncident>(incidents);
        Collections.sort(copy);
        return copy;
    }

    public synchronized List<RescueIncident> getPendingIncidents() {
        List<RescueIncident> pending = new ArrayList<RescueIncident>();
        for (RescueIncident incident : getAllIncidents()) {
            if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                pending.add(incident);
            }
        }
        return pending;
    }

    // ------------------------------------------------------------ teams

    public synchronized void registerTeam(RescueTeam team) throws InvalidInputException {
        if (findTeam(team.getTeamId()) != null) {
            throw new InvalidInputException("Team ID already exists: " + team.getTeamId());
        }
        teams.add(team);
        log.info("Registered team " + team.getTeamId());
        autoSave();
    }

    public synchronized RescueTeam getTeam(String id) throws NotFoundException {
        RescueTeam team = findTeam(id);
        if (team == null) {
            throw new NotFoundException("Team not found: " + id);
        }
        return team;
    }

    private RescueTeam findTeam(String id) {
        for (RescueTeam team : teams) {
            if (team.getTeamId().equalsIgnoreCase(id.trim())) {
                return team;
            }
        }
        return null;
    }

    public synchronized List<RescueTeam> getTeams() {
        List<RescueTeam> copy = new ArrayList<RescueTeam>(teams);
        Collections.sort(copy, new Comparator<RescueTeam>() {
            @Override
            public int compare(RescueTeam a, RescueTeam b) {
                return a.getTeamId().compareTo(b.getTeamId());
            }
        });
        return copy;
    }

    // how many incidents the team is working on right now
    public synchronized int getWorkload(RescueTeam team) {
        int count = 0;
        for (RescueIncident incident : incidents) {
            if (incident.getStatus().isActive() && incident.getAssignedTeamId().equals(team.getTeamId())) {
                count++;
            }
        }
        return count;
    }

    public synchronized String getTeamStatus(RescueTeam team) {
        if (team.isUnavailable()) {
            return "UNAVAILABLE";
        }
        if (getWorkload(team) >= team.getMaxIncidents()) {
            return "ASSIGNED";   // full
        }
        return "AVAILABLE";
    }

    // ------------------------------------------------------------ assigning

    // true if the team can handle the animal, has the skills and equipment, and has room for more work
    private boolean isSuitable(RescueIncident incident, RescueTeam team) {
        if (team.isUnavailable() || getWorkload(team) >= team.getMaxIncidents()) {
            return false;
        }
        if (!team.handles(incident.getAnimal().getCategory())) {
            return false;
        }
        for (String skill : incident.getRequiredSkills()) {
            if (!team.hasSkill(skill)) {
                return false;
            }
        }
        for (String item : incident.getEquipment()) {
            if (!team.hasEquipment(item)) {
                return false;
            }
        }
        return true;
    }

    // suitable teams, best first: teams based in the same area, then the ones with the least work
    public synchronized List<RescueTeam> findSuitableTeams(final RescueIncident incident) {
        List<RescueTeam> result = new ArrayList<RescueTeam>();
        for (RescueTeam team : teams) {
            if (isSuitable(incident, team)) {
                result.add(team);
            }
        }
        Collections.sort(result, new Comparator<RescueTeam>() {
            @Override
            public int compare(RescueTeam a, RescueTeam b) {
                boolean aSame = a.getBaseArea().equalsIgnoreCase(incident.getArea());
                boolean bSame = b.getBaseArea().equalsIgnoreCase(incident.getArea());
                if (aSame != bSame) {
                    return aSame ? -1 : 1;
                }
                int workloadA = getWorkload(a);
                int workloadB = getWorkload(b);
                if (workloadA != workloadB) {
                    return workloadA - workloadB;
                }
                return a.getTeamId().compareTo(b.getTeamId());
            }
        });
        return result;
    }

    // gives an incident to a team after checking everything again
    public synchronized void assignTeam(String incidentId, String teamId) throws RescueException {
        RescueIncident incident = getIncident(incidentId);
        RescueTeam team = getTeam(teamId);

        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new InvalidInputException("Incident " + incident.getId() + " is already "
                    + incident.getStatus());
        }
        if (team.isUnavailable()) {
            throw new TeamUnavailableException("Team " + team.getTeamId() + " is not available");
        }
        if (getWorkload(team) >= team.getMaxIncidents()) {
            throw new TeamUnavailableException("Team " + team.getTeamId() + " already has the maximum of "
                    + team.getMaxIncidents() + " incidents");
        }
        if (!team.handles(incident.getAnimal().getCategory())) {
            throw new InvalidInputException("Team " + team.getTeamId() + " does not handle "
                    + incident.getAnimal().getCategory() + " incidents");
        }
        for (String skill : incident.getRequiredSkills()) {
            if (!team.hasSkill(skill)) {
                throw new InvalidInputException("Team " + team.getTeamId() + " does not have the skill " + skill);
            }
        }
        for (String item : incident.getEquipment()) {
            if (!team.hasEquipment(item)) {
                throw new InvalidInputException("Team " + team.getTeamId() + " does not have the equipment: " + item);
            }
        }

        incident.setAssignedTeamId(team.getTeamId());
        incident.setStatus(IncidentStatus.ASSIGNED);
        log.info("Incident " + incident.getId() + " assigned to team " + team.getTeamId());
        autoSave();
    }

    // moves an incident to the next step (ASSIGNED -> IN_PROGRESS -> COMPLETED)
    public synchronized void updateStatus(String incidentId, IncidentStatus newStatus) throws RescueException {
        RescueIncident incident = getIncident(incidentId);
        if (newStatus == IncidentStatus.ASSIGNED) {
            throw new InvalidInputException("Use 'Find and assign a team' to assign an incident");
        }
        if (incident.getStatus().next() != newStatus) {
            IncidentStatus next = incident.getStatus().next();
            throw new InvalidInputException("Cannot change " + incident.getId() + " from "
                    + incident.getStatus() + " to " + newStatus
                    + (next == null ? ". It is already finished" : ". The next step is " + next));
        }
        incident.setStatus(newStatus);
        log.info("Incident " + incident.getId() + " is now " + newStatus);
        autoSave();
    }

    // ------------------------------------------------------------ saving

    public synchronized void saveAll() throws FileHandlingException {
        fileManager.writeTeams(teamsFile, teams);
        fileManager.writeIncidents(incidentsFile, incidents);
    }

    // saves after every change; if saving fails the change stays in memory and we remember the problem
    private void autoSave() {
        try {
            saveAll();
            saveFailed = false;
        } catch (FileHandlingException e) {
            saveFailed = true;
            log.severe("Could not save: " + e.getMessage());
        }
    }

    public boolean hasSaveFailed() {
        return saveFailed;
    }

    public synchronized String buildReport() {
        int[] statusCounts = new int[IncidentStatus.values().length];
        for (RescueIncident incident : incidents) {
            statusCounts[incident.getStatus().ordinal()]++;
        }
        StringBuilder text = new StringBuilder();
        text.append("URBAN WILDLIFE RESCUE - SUMMARY REPORT\n");
        text.append("Total incidents: ").append(incidents.size()).append("\n");
        for (IncidentStatus status : IncidentStatus.values()) {
            text.append("  ").append(status).append(": ").append(statusCounts[status.ordinal()]).append("\n");
        }
        text.append("\nTeams\n");
        for (RescueTeam team : getTeams()) {
            text.append("  ").append(team.getTeamId()).append(" (").append(team.getBaseArea()).append(") ")
                    .append(getTeamStatus(team)).append(", workload ").append(getWorkload(team))
                    .append("/").append(team.getMaxIncidents()).append("\n");
        }
        return text.toString();
    }

    public void saveReport(File file) throws FileHandlingException {
        fileManager.writeText(file, buildReport());
    }

    // ------------------------------------------------------------ worker threads

    // registers several reports at the same time on the worker threads, then saves once
    public List<String> submitReports(List<RescueIncident> reports) {
        List<Callable<String>> jobs = new ArrayList<Callable<String>>();
        for (RescueIncident report : reports) {
            jobs.add(new ReportTask(this, report));
        }
        List<String> ids = new ArrayList<String>();
        try {
            List<Future<String>> results = workers.invokeAll(jobs);
            for (Future<String> result : results) {
                ids.add(result.get());
            }
        } catch (Exception e) {
            log.severe("A report could not be processed: " + e);
        }
        autoSave();
        return ids;
    }

    // looks for suitable teams for every pending incident at the same time
    public List<String> searchTeamsForPending() {
        List<Callable<String>> jobs = new ArrayList<Callable<String>>();
        for (final RescueIncident incident : getPendingIncidents()) {
            jobs.add(new Callable<String>() {
                @Override
                public String call() {
                    String line = incident.getId() + " -> ";
                    List<RescueTeam> found = findSuitableTeams(incident);
                    if (found.isEmpty()) {
                        return line + "no suitable team";
                    }
                    for (int i = 0; i < found.size(); i++) {
                        line = line + (i > 0 ? ", " : "") + found.get(i).getTeamId();
                    }
                    return line;
                }
            });
        }
        List<String> lines = new ArrayList<String>();
        try {
            for (Future<String> result : workers.invokeAll(jobs)) {
                lines.add(result.get());
            }
        } catch (Exception e) {
            log.severe("Team search failed: " + e);
        }
        return lines;
    }

    // call this when the program ends
    public void shutdown() {
        workers.shutdown();
        try {
            workers.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
