public class BoxType {
    private final char classId;
    private final int length;
    private final int width;
    private final int height;

    public BoxType(char classId, int length, int width, int height){
        if (Character.isWhitespace(classId) || length <= 0 || width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Box type must have an ID and positive dimensions.");
        }
        this.classId = classId;
        this.length = length;
        this.width = width;
        this.height = height;
    }

    public char getClassId(){return this.classId;}
    public int getLength(){return this.length;}
    public int getWidth(){return this.width;}
    public int getHeight(){return this.height;}
}
