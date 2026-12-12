package wildliferescue.model;

/** A mammal such as a monkey, civet or dog. */
public class Mammal extends Animal {

    public Mammal(String species) {
        super(species);
    }

    @Override
    public String getCategory() {
        return "MAMMAL";
    }

    @Override
    public String getAdvice() {
        return "Stay calm, keep people and pets back and do not try to feed it.";
    }
}
