package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

/** Where the animal is. Riskier places give more points, and some places need an extra skill. */
public enum Environment {
    ROAD(20, ""),
    ROOFTOP(16, "HEIGHT_RESCUE"),
    WATER(14, "WATER_RESCUE"),
    RESIDENTIAL(8, ""),
    PARK(5, "");

    private int riskPoints;
    private String extraSkill;

    Environment(int riskPoints, String extraSkill) {
        this.riskPoints = riskPoints;
        this.extraSkill = extraSkill;
    }

    public int getRiskPoints() {
        return riskPoints;
    }

    // empty text means no extra skill is needed
    public String getExtraSkill() {
        return extraSkill;
    }

    public static Environment fromText(String text) throws InvalidInputException {
        String t = text == null ? "" : text.trim().toUpperCase();
        for (Environment e : values()) {
            if (e.name().equals(t)) {
                return e;
            }
        }
        throw new InvalidInputException("Invalid environment '" + text
                + "'. Use ROAD, ROOFTOP, WATER, RESIDENTIAL or PARK");
    }
}
