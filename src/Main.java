import java.io.File;
import java.io.IOException;

public class Main {
    public static void main(String[] args) throws IOException {
        ReceivingSystem receiving = new ReceivingSystem();
        receiving.loadTypes(new File("types.txt"));
        receiving.loadData(new File("data.txt"));
        PlacementSystem placement = new PlacementSystem(receiving);
        DisplaySystem display = new DisplaySystem(receiving, placement);
        display.start();
    }
}
