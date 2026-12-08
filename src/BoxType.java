public class BoxType {
    private char classId;
    private int length;
    private int width;
    private int height;

    public BoxType(char classId, int length, int width, int height){
        this.classId = classId;
        this.length = length;
        this.width = width;
        this.height = height;
    }

    public int getLength(){return this.length;}
    public int getWidth(){return this.width;}
    public int getHeight(){return this.height;}
}
