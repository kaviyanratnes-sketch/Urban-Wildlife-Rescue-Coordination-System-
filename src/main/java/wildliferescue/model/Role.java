package wildliferescue.model;

/** The three kinds of user. Each role may only use some of the menu options. */
public enum Role {
    REPORTER("Reporter", new int[] {1}),
    COORDINATOR("Rescue Coordinator", new int[] {1, 2, 3, 4, 5, 6, 7, 9, 10, 11}),
    RESCUE_TEAM("Rescue Team", new int[] {1, 2, 8});

    private final String title;
    private final int[] options;   // the menu numbers this role may use (0 = log out is always allowed)

    private Role(String title, int[] options) {
        this.title = title;
        this.options = options;
    }

    public String getTitle() {
        return title;
    }

    public boolean canUse(int option) {
        if (option == 0) {
            return true;
        }
        for (int allowed : options) {
            if (allowed == option) {
                return true;
            }
        }
        return false;
    }
}
