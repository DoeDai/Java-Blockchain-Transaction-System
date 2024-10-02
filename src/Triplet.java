import java.io.Serializable;

public class Triplet<A, B, C> implements Serializable{
    private A first;
    private B second;
    private C third;

    public Triplet(A string, B second, C third) {
        this.first = string;
        this.second = second;
        this.third = third;
    }

    public A getFirst() {
        return first;
    }

    public B getSecond() {
        return second;
    }

    public C getThird() {
        return third;
    }

    public void setFirst(A first) {
        this.first = first;
    }

    public void setSecond(B second) {
        this.second = second;
    }

    public void setThird(C third) {
        this.third = third;
    }

    @Override
    public String toString() {
        return "Triplet{" +
                "first=" + first +
                ", second=" + second +
                ", third=" + third +
                '}';
    }

    public static void main(String[] args) {
        // Create a Triplet with three different types of objects
        Triplet<String, Integer, Double> triplet = new Triplet<>("Hello", 42, 3.14);

        // Access the elements
        String first = triplet.getFirst();
        Integer second = triplet.getSecond();
        Double third = triplet.getThird();

        // Print the values
        System.out.println("First: " + first);
        System.out.println("Second: " + second);
        System.out.println("Third: " + third);
    }
}