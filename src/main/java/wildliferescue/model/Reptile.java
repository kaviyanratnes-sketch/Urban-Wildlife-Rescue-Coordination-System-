package wildliferescue.model;

/** A reptile such as a snake or a monitor lizard. */
public class Reptile extends Animal {

    public Reptile(String species) {
        super(species);
    }

    @Override
    public String getCategory() {
        return "REPTILE";
    }

    @Override
    public String getAdvice() {
        return "Keep your distance, do not touch it and keep pets away.";
    }
}
