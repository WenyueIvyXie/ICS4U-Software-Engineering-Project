public class Box {
    private final BoxType boxType;
    private final String boxId;
    private final int weight;
    private int xPos = 0;
    private int yPos = 0;

    public Box(BoxType boxType, String id, int weight){
        if (boxType == null || id == null || id.isBlank() || weight < 0) {
            throw new IllegalArgumentException("Box requires a type, ID, and non-negative weight.");
        }
        this.boxType = boxType;
        this.boxId = id;
        this.weight = weight;
    }

    public void setPosition(int x, int y){
        this.xPos = x;
        this.yPos = y;
    }

    public String getBoxId(){return this.boxId;}
    public char getBoxType(){return this.boxType.getClassId();}
    public int getLength(){return this.boxType.getLength();}
    public int getWidth(){return this.boxType.getWidth();}
    public int getHeight(){return this.boxType.getHeight();}
    public int getWeight(){return this.weight;}
    public int getXPos(){return this.xPos;}
    public int getYPos(){return this.yPos;}
}
