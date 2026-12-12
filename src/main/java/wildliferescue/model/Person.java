package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

/** Parent class for the people in the system. */
public abstract class Person {

    private String name;

    public Person(String name) throws InvalidInputException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidInputException("Name cannot be empty");
        }
        this.name = name.trim();
    }

    public String getName() {
        return name;
    }

    // every kind of person describes its own role
    public abstract String getRole();
}
