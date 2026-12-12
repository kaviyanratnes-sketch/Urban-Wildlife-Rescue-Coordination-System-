package wildliferescue.model;

/** How urgent an incident is. */
public enum PriorityLevel {
    LOW, MEDIUM, HIGH, CRITICAL;

    // 75 and above is critical, 55 to 74 high, 30 to 54 medium, anything lower is low
    public static PriorityLevel fromScore(int score) {
        if (score >= 75) {
            return CRITICAL;
        } else if (score >= 55) {
            return HIGH;
        } else if (score >= 30) {
            return MEDIUM;
        }
        return LOW;
    }
}
