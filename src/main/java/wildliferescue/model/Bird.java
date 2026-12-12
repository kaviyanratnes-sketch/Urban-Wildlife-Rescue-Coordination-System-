package wildliferescue.model;

/** A bird. */
public class Bird extends Animal {

    public Bird(String species) {
        super(species);
    }

    @Override
    public String getCategory() {
        return "BIRD";
    }

    @Override
    public String getAdvice() {
        return "Keep it in a quiet, dark box and do not give food or water.";
    }
}
