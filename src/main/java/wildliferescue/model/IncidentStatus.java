package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

/** An incident moves through these steps in order. */
public enum IncidentStatus {
    PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, COMPLETED;

    // the step that comes after this one, or null when the incident is already completed
    public IncidentStatus next() {
        if (this == COMPLETED) {
            return null;
        }
        return values()[ordinal() + 1];
    }

    // an active incident is being handled by a team, so it uses up some of the team's capacity
    public boolean isActive() {
        return this == ASSIGNED || this == IN_PROGRESS;
    }

    public static IncidentStatus fromText(String text) throws InvalidInputException {
        String t = text == null ? "" : text.trim().toUpperCase().replace(' ', '_');
        for (IncidentStatus s : values()) {
            if (s.name().equals(t)) {
                return s;
            }
        }
        throw new InvalidInputException("Invalid status '" + text + "'");
    }
}
