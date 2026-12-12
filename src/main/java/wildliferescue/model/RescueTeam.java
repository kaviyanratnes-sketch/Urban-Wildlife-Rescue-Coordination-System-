package wildliferescue.model;

import java.util.ArrayList;
import java.util.List;

import wildliferescue.exception.InvalidInputException;

/** A rescue team. How busy it is gets worked out from the incidents assigned to it. */
public class RescueTeam {

    private String teamId;
    private String baseArea;
    private List<TeamMember> members;
    private List<String> categories;   // BIRD, REPTILE, MAMMAL
    private List<String> skills;       // for example BIRD_HANDLING, HEIGHT_RESCUE
    private List<String> equipment;
    private int maxIncidents;
    private boolean unavailable;       // set by hand, for example when the team is off duty

    public RescueTeam(String teamId, String baseArea, List<TeamMember> members, List<String> categories,
                      List<String> skills, List<String> equipment, boolean unavailable, int maxIncidents)
            throws InvalidInputException {
        if (teamId == null || teamId.trim().isEmpty() || baseArea == null || baseArea.trim().isEmpty()) {
            throw new InvalidInputException("A team needs an ID and a base area");
        }
        if (members.isEmpty()) {
            throw new InvalidInputException("Team " + teamId + " needs at least one member");
        }
        if (categories.isEmpty()) {
            throw new InvalidInputException("Team " + teamId + " must handle at least one animal type");
        }
        if (maxIncidents < 1 || maxIncidents > 20) {
            throw new InvalidInputException("Team " + teamId + ": maximum incidents must be from 1 to 20");
        }
        this.teamId = teamId.trim();
        this.baseArea = baseArea.trim();
        this.members = members;
        this.categories = new ArrayList<String>();
        for (String c : categories) {
            this.categories.add(c.trim().toUpperCase());
        }
        this.skills = new ArrayList<String>();
        for (String s : skills) {
            this.skills.add(s.trim().toUpperCase());
        }
        this.equipment = equipment;
        this.unavailable = unavailable;
        this.maxIncidents = maxIncidents;
    }

    public boolean handles(String category) {
        return categories.contains(category);
    }

    public boolean hasSkill(String skill) {
        return skills.contains(skill.toUpperCase());
    }

    public boolean hasEquipment(String item) {
        for (String e : equipment) {
            if (e.equalsIgnoreCase(item.trim())) {
                return true;
            }
        }
        return false;
    }

    public String getTeamId() { return teamId; }
    public String getBaseArea() { return baseArea; }
    public List<TeamMember> getMembers() { return members; }
    public List<String> getCategories() { return categories; }
    public List<String> getSkills() { return skills; }
    public List<String> getEquipment() { return equipment; }
    public int getMaxIncidents() { return maxIncidents; }
    public boolean isUnavailable() { return unavailable; }
    public void setUnavailable(boolean unavailable) { this.unavailable = unavailable; }
}
