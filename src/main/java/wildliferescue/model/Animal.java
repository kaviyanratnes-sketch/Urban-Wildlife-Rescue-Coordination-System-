package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

/** Parent class of the animals that can be reported. */
public abstract class Animal {

    private String species;

    public Animal(String species) {
        if (species == null || species.trim().isEmpty()) {
            this.species = "Unknown";
        } else {
            this.species = species.trim();
        }
    }

    public String getSpecies() {
        return species;
    }

    // "BIRD", "REPTILE" or "MAMMAL"
    public abstract String getCategory();

    // short advice for the person waiting with the animal, different for each kind
    public abstract String getAdvice();

    // the skill a team needs to rescue this animal, for example BIRD_HANDLING
    public String getRequiredSkill() {
        return getCategory() + "_HANDLING";
    }

    // creates the right kind of animal from the text typed by the user
    public static Animal createAnimal(String type, String species) throws InvalidInputException {
        String t = type == null ? "" : type.trim().toUpperCase();
        if (t.equals("BIRD")) {
            return new Bird(species);
        } else if (t.equals("REPTILE")) {
            return new Reptile(species);
        } else if (t.equals("MAMMAL")) {
            return new Mammal(species);
        }
        throw new InvalidInputException("Invalid animal type '" + type + "'. Use BIRD, REPTILE or MAMMAL");
    }
}
