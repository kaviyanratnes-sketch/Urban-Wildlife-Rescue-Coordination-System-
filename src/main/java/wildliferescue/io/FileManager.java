package wildliferescue.io;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.io.FileOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import wildliferescue.exception.FileHandlingException;
import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.RescueException;
import wildliferescue.model.Animal;
import wildliferescue.model.Condition;
import wildliferescue.model.Environment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.TeamMember;
import wildliferescue.util.AppLogger;

/**
 * Reads and writes the CSV files.
 * A row that cannot be read is skipped and described in the errors list, so one bad row never stops the load.
 * When saving, the data is written to a temporary file first and then renamed, so a failed save
 * cannot destroy the old file. Cells cannot contain line breaks. Lists inside a cell use | between items.
 */
public class FileManager {

    private static Logger log = AppLogger.getLogger();

    private static final String TEAM_HEADER =
            "teamId,baseArea,members,categories,skills,equipment,status,maxIncidents";
    private static final String INCIDENT_HEADER = "incidentId,animalType,species,condition,address,area,"
            + "environment,animalCount,immediateDanger,specialRequirements,reporterName,reporterPhone,"
            + "reporterEmail,reportedAt,priorityScore,priorityLevel,status,assignedTeamId";

    // ------------------------------------------------------------ reading

    public synchronized List<RescueTeam> readTeams(File file, List<String> errors) throws FileHandlingException {
        List<String> lines = readLines(file, TEAM_HEADER);
        List<RescueTeam> teams = new ArrayList<RescueTeam>();
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).trim().isEmpty()) {
                continue;
            }
            try {
                teams.add(parseTeam(splitLine(lines.get(i))));
            } catch (RescueException e) {
                errors.add("Line " + (i + 1) + ": " + e.getMessage());
                log.warning("Skipped line " + (i + 1) + " of " + file.getName() + ": " + e.getMessage());
            }
        }
        return teams;
    }

    public synchronized List<RescueIncident> readIncidents(File file, List<String> errors)
            throws FileHandlingException {
        List<String> lines = readLines(file, INCIDENT_HEADER);
        List<RescueIncident> incidents = new ArrayList<RescueIncident>();
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).trim().isEmpty()) {
                continue;
            }
            try {
                incidents.add(parseIncident(splitLine(lines.get(i))));
            } catch (RescueException e) {
                errors.add("Line " + (i + 1) + ": " + e.getMessage());
                log.warning("Skipped line " + (i + 1) + " of " + file.getName() + ": " + e.getMessage());
            }
        }
        return incidents;
    }

    // reads the whole file and checks the first line is the header we expect
    private List<String> readLines(File file, String expectedHeader) throws FileHandlingException {
        if (!file.isFile()) {
            throw new FileHandlingException("File not found: " + file.getAbsolutePath());
        }
        List<String> lines = new ArrayList<String>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"))) {
            String line = reader.readLine();
            while (line != null) {
                lines.add(line);
                line = reader.readLine();
            }
        } catch (IOException e) {
            throw new FileHandlingException("Could not read " + file.getName() + ": " + e.getMessage());
        }
        if (lines.isEmpty()) {
            throw new FileHandlingException(file.getName() + " is empty");
        }
        String header = lines.get(0).replace("﻿", "").replace(" ", "");   // removes a BOM from Excel
        if (!header.equalsIgnoreCase(expectedHeader)) {
            throw new FileHandlingException("Wrong first line in " + file.getName()
                    + ". It should be: " + expectedHeader);
        }
        return lines;
    }

    private RescueTeam parseTeam(List<String> cells) throws RescueException {
        if (cells.size() != 8) {
            throw new InvalidInputException("Expected 8 columns but found " + cells.size());
        }
        List<TeamMember> members = new ArrayList<TeamMember>();
        for (String text : splitList(cells.get(2))) {
            int colon = text.indexOf(':');
            if (colon < 0) {
                members.add(new TeamMember(text, ""));
            } else {
                members.add(new TeamMember(text.substring(0, colon), text.substring(colon + 1)));
            }
        }
        List<String> categories = splitList(cells.get(3));
        for (String category : categories) {
            Animal.createAnimal(category, "");   // makes sure it is BIRD, REPTILE or MAMMAL
        }
        boolean unavailable = cells.get(6).trim().equalsIgnoreCase("UNAVAILABLE");
        int max = toNumber(cells.get(7), "maxIncidents");
        return new RescueTeam(cells.get(0), cells.get(1), members, categories, splitList(cells.get(4)),
                splitList(cells.get(5)), unavailable, max);
    }

    private RescueIncident parseIncident(List<String> cells) throws RescueException {
        if (cells.size() != 18) {
            throw new InvalidInputException("Expected 18 columns but found " + cells.size());
        }
        String id = cells.get(0).trim();
        if (id.isEmpty()) {
            throw new InvalidInputException("The incident ID is empty");
        }
        Animal animal = Animal.createAnimal(cells.get(1), cells.get(2));
        Condition condition = Condition.fromText(cells.get(3));
        Environment environment = Environment.fromText(cells.get(6));
        int count = toNumber(cells.get(7), "animalCount");
        boolean danger = toYesNo(cells.get(8));
        Reporter reporter = new Reporter(cells.get(10), cells.get(11), cells.get(12));

        RescueIncident incident = new RescueIncident(animal, condition, cells.get(4), cells.get(5), environment,
                count, danger, splitList(cells.get(9)), reporter);
        incident.setId(id);

        if (!cells.get(13).trim().isEmpty()) {
            try {
                incident.setReportedAt(LocalDateTime.parse(cells.get(13).trim()));
            } catch (DateTimeParseException e) {
                throw new InvalidInputException("Invalid date and time '" + cells.get(13).trim()
                        + "' (use 2026-11-20T08:15:00)");
            }
        }
        // columns 14 and 15 (score and level) are ignored: the program calculates them again
        IncidentStatus status = IncidentStatus.PENDING_ASSIGNMENT;
        if (!cells.get(16).trim().isEmpty()) {
            status = IncidentStatus.fromText(cells.get(16));
        }
        String teamId = cells.get(17).trim();
        if (status != IncidentStatus.PENDING_ASSIGNMENT && teamId.isEmpty()) {
            throw new InvalidInputException("Status " + status + " needs an assignedTeamId");
        }
        incident.setStatus(status);
        if (status != IncidentStatus.PENDING_ASSIGNMENT) {
            incident.setAssignedTeamId(teamId);
        }
        return incident;
    }

    private int toNumber(String text, String column) throws InvalidInputException {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException(column + " must be a whole number but was '" + text.trim() + "'");
        }
    }

    private boolean toYesNo(String text) throws InvalidInputException {
        String t = text.trim().toUpperCase();
        if (t.equals("YES") || t.equals("TRUE")) {
            return true;
        }
        if (t.equals("NO") || t.equals("FALSE")) {
            return false;
        }
        throw new InvalidInputException("immediateDanger must be YES or NO but was '" + text.trim() + "'");
    }

    // splits "a|b|c" into a list
    private List<String> splitList(String text) {
        List<String> items = new ArrayList<String>();
        for (String part : text.split("\\|")) {
            if (!part.trim().isEmpty()) {
                items.add(part.trim());
            }
        }
        return items;
    }

    // splits one CSV line into cells; a cell in "double quotes" can contain commas
    private List<String> splitLine(String line) {
        List<String> cells = new ArrayList<String>();
        StringBuilder cell = new StringBuilder();
        boolean insideQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (insideQuotes) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cell.append('"');   // two quotes in a row mean one quote character
                    i++;
                } else if (c == '"') {
                    insideQuotes = false;
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                insideQuotes = true;
            } else if (c == ',') {
                cells.add(cell.toString());
                cell.setLength(0);
            } else {
                cell.append(c);
            }
        }
        cells.add(cell.toString());
        return cells;
    }

    // ------------------------------------------------------------ writing

    public synchronized void writeTeams(File file, List<RescueTeam> teams) throws FileHandlingException {
        StringBuilder text = new StringBuilder(TEAM_HEADER + "\n");
        for (RescueTeam team : teams) {
            List<String> members = new ArrayList<String>();
            for (TeamMember member : team.getMembers()) {
                members.add(member.getName() + ":" + member.getSpeciality());
            }
            text.append(row(team.getTeamId(), team.getBaseArea(), join(members), join(team.getCategories()),
                    join(team.getSkills()), join(team.getEquipment()),
                    team.isUnavailable() ? "UNAVAILABLE" : "AVAILABLE", "" + team.getMaxIncidents()));
        }
        writeFile(file, text.toString());
    }

    public synchronized void writeIncidents(File file, List<RescueIncident> incidents)
            throws FileHandlingException {
        StringBuilder text = new StringBuilder(INCIDENT_HEADER + "\n");
        for (RescueIncident i : incidents) {
            text.append(row(i.getId(), i.getAnimal().getCategory(), i.getAnimal().getSpecies(),
                    i.getCondition().name(), i.getAddress(), i.getArea(), i.getEnvironment().name(),
                    "" + i.getAnimalCount(), i.isImmediateDanger() ? "YES" : "NO", join(i.getEquipment()),
                    i.getReporter().getName(), i.getReporter().getPhone(), i.getReporter().getEmail(),
                    i.getReportedAt().toString(), "" + i.getPriorityScore(), i.getPriorityLevel().name(),
                    i.getStatus().name(), i.getAssignedTeamId()));
        }
        writeFile(file, text.toString());
    }

    public synchronized void writeText(File file, String text) throws FileHandlingException {
        writeFile(file, text);
    }

    private String join(List<String> items) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                text.append("|");
            }
            text.append(items.get(i));
        }
        return text.toString();
    }

    // builds one CSV line from the cells
    private String row(String... cells) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                line.append(",");
            }
            line.append(quote(cells[i]));
        }
        return line.append("\n").toString();
    }

    // puts a cell in quotes if it has a comma or a quote in it
    private String quote(String cell) {
        String c = cell.replace("\n", " ").replace("\r", " ");
        if (c.contains(",") || c.contains("\"")) {
            return "\"" + c.replace("\"", "\"\"") + "\"";
        }
        return c;
    }

    // writes to a temporary file and then replaces the real file, so a failure keeps the old file
    private void writeFile(File file, String text) throws FileHandlingException {
        File folder = file.getAbsoluteFile().getParentFile();
        File temp = new File(folder, file.getName() + ".tmp");
        try {
            folder.mkdirs();
            try (Writer writer = new OutputStreamWriter(new FileOutputStream(temp), "UTF-8")) {
                writer.write(text);
            }
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            temp.delete();
            throw new FileHandlingException("Could not write " + file.getName() + ": " + e.getMessage());
        }
    }
}
