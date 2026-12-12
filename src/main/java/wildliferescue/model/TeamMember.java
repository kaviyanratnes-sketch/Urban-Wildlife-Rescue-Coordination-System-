package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

/** A person who works in a rescue team, for example a vet or a climber. */
public class TeamMember extends Person {

    private String speciality;

    public TeamMember(String name, String speciality) throws InvalidInputException {
        super(name);
        if (speciality == null || speciality.trim().isEmpty()) {
            this.speciality = "Member";
        } else {
            this.speciality = speciality.trim();
        }
    }

    public String getSpeciality() {
        return speciality;
    }

    @Override
    public String getRole() {
        return speciality;
    }
}
