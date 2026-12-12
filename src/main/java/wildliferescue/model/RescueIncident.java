package wildliferescue.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import wildliferescue.exception.InvalidInputException;

/** One report of an animal that needs help. Incidents are sorted with the most urgent first. */
public class RescueIncident implements Comparable<RescueIncident> {

    private String id = "";
    private Animal animal;
    private Condition condition;
    private String address;
    private String area;
    private Environment environment;
    private int animalCount;
    private boolean immediateDanger;
    private List<String> equipment;   // equipment the rescue needs
    private Reporter reporter;
    private LocalDateTime reportedAt;
    private int priorityScore;
    private PriorityLevel priorityLevel = PriorityLevel.LOW;
    private IncidentStatus status = IncidentStatus.PENDING_ASSIGNMENT;
    private String assignedTeamId = "";

    public RescueIncident(Animal animal, Condition condition, String address, String area,
                          Environment environment, int animalCount, boolean immediateDanger,
                          List<String> equipment, Reporter reporter) throws InvalidInputException {
        if (address == null || address.trim().isEmpty() || area == null || area.trim().isEmpty()) {
            throw new InvalidInputException("Both the address and the area are required");
        }
        if (animalCount < 1 || animalCount > 1000) {
            throw new InvalidInputException("The number of animals must be between 1 and 1000");
        }
        this.animal = animal;
        this.condition = condition;
        this.address = address.trim();
        this.area = area.trim();
        this.environment = environment;
        this.animalCount = animalCount;
        this.immediateDanger = immediateDanger;
        this.equipment = new ArrayList<String>(equipment);
        this.reporter = reporter;
        this.reportedAt = LocalDateTime.now().withNano(0);
    }

    // the skills a team needs: the animal's skill, plus one more for rooftops and water
    public List<String> getRequiredSkills() {
        List<String> skills = new ArrayList<String>();
        skills.add(animal.getRequiredSkill());
        if (!environment.getExtraSkill().isEmpty()) {
            skills.add(environment.getExtraSkill());
        }
        return skills;
    }

    @Override
    public int compareTo(RescueIncident other) {
        if (priorityScore != other.priorityScore) {
            return other.priorityScore - priorityScore;   // higher score first
        }
        return reportedAt.compareTo(other.reportedAt);    // then the older report first
    }

    public String getId() { return id; }
    public Animal getAnimal() { return animal; }
    public Condition getCondition() { return condition; }
    public String getAddress() { return address; }
    public String getArea() { return area; }
    public Environment getEnvironment() { return environment; }
    public int getAnimalCount() { return animalCount; }
    public boolean isImmediateDanger() { return immediateDanger; }
    public List<String> getEquipment() { return equipment; }
    public Reporter getReporter() { return reporter; }
    public LocalDateTime getReportedAt() { return reportedAt; }
    public int getPriorityScore() { return priorityScore; }
    public PriorityLevel getPriorityLevel() { return priorityLevel; }
    public IncidentStatus getStatus() { return status; }
    public String getAssignedTeamId() { return assignedTeamId; }

    public void setId(String id) { this.id = id; }
    public void setReportedAt(LocalDateTime reportedAt) { this.reportedAt = reportedAt; }
    public void setStatus(IncidentStatus status) { this.status = status; }
    public void setAssignedTeamId(String teamId) { this.assignedTeamId = teamId; }

    public void setPriority(int score, PriorityLevel level) {
        this.priorityScore = score;
        this.priorityLevel = level;
    }
}
