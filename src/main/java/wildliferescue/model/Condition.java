package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

/** The state the animal is in. Each condition gives some priority points. */
public enum Condition {
    INJURED(30), TRAPPED(25), ABANDONED(15), DISPLACED(10);

    private int points;

    Condition(int points) {
        this.points = points;
    }

    public int getPoints() {
        return points;
    }

    public static Condition fromText(String text) throws InvalidInputException {
        String t = text == null ? "" : text.trim().toUpperCase();
        for (Condition c : values()) {
            if (c.name().equals(t)) {
                return c;
            }
        }
        throw new InvalidInputException("Invalid condition '" + text + "'. Use INJURED, TRAPPED, ABANDONED or DISPLACED");
    }
}
