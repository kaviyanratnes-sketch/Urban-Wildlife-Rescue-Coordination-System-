package wildliferescue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import wildliferescue.model.Animal;
import wildliferescue.model.Condition;
import wildliferescue.model.Environment;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.TeamMember;

/** Small helper methods that build objects for the tests. */
public class TestData {

    public static RescueIncident incident(String type, String condition, String environment, String area,
                                          int count, boolean danger, String... equipment) throws Exception {
        return new RescueIncident(Animal.createAnimal(type, "Test animal"), Condition.fromText(condition),
                "1 Test Road", area, Environment.fromText(environment), count, danger,
                Arrays.asList(equipment), new Reporter("Test Reporter", "0771234567", ""));
    }

    // a team in the given area that handles one animal type and has a net and an animal carrier
    public static RescueTeam team(String id, String area, String category, int max) throws Exception {
        return team(id, area, category, false, max, "Net", "Animal carrier");
    }

    public static RescueTeam team(String id, String area, String category, boolean unavailable, int max,
                                  String... equipment) throws Exception {
        List<TeamMember> members = new ArrayList<TeamMember>();
        members.add(new TeamMember("Alex", "Leader"));
        List<String> categories = Arrays.asList(category);
        List<String> skills = Arrays.asList(category + "_HANDLING");
        return new RescueTeam(id, area, members, categories, skills, Arrays.asList(equipment), unavailable, max);
    }
}
