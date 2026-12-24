package greymerk.roguelike.worldgen;

public class Coord {

    private int x;
    private int y;
    private int z;

    public Coord(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Coord(Coord toClone) {
        this.x = toClone.x;
        this.y = toClone.y;
        this.z = toClone.z;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public void add(Cardinal dir, int amount) {

        switch (dir) {
            case EAST:
                x += amount;
                return;
            case WEST:
                x -= amount;
                return;
            case UP:
                y += amount;
                return;
            case DOWN:
                y -= amount;
                return;
            case NORTH:
                z -= amount;
                return;
            case SOUTH:
                z += amount;
                return;

        }
    }

    public void add(int x, int y, int z) {
        this.x += x;
        this.y += y;
        this.z += z;
    }

    public Coord add(Coord other) {
        x += other.x;
        y += other.y;
        z += other.z;
        return this;
    }

    public Coord sub(Coord other) {
        x -= other.x;
        y -= other.y;
        z -= other.z;
        return this;
    }

    public void add(Cardinal dir) {
        add(dir, 1);
    }

    public double distance(Coord other) {
        double side1 = Math.abs(this.getX() - other.getX());
        double side2 = Math.abs(this.getZ() - other.getZ());

        return Math.sqrt((side1 * side1) + (side2 * side2));
    }

    // Arranges two coords so that the they create a positive cube.
    // used in fill routines.
    public static void correct(Coord one, Coord two) {

        int temp;

        if (two.x < one.x) {
            temp = two.x;
            two.x = one.x;
            one.x = temp;
        }

        if (two.y < one.y) {
            temp = two.y;
            two.y = one.y;
            one.y = temp;
        }

        if (two.z < one.z) {
            temp = two.z;
            two.z = one.z;
            one.z = temp;
        }
    }

    @Override
    public int hashCode() {
        int result = 17;
        result = 31 * result + x;
        result = 31 * result + y;
        result = 31 * result + z;
        return result;
    }

    @Override
    public String toString() {
        String toReturn = "";
        toReturn += "x: " + x + " ";
        toReturn += "y: " + y + " ";
        toReturn += "z: " + z;
        return toReturn;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Coord)) return false;

        Coord other = (Coord) o;

        return x == other.x && y == other.y && z == other.z;
    }

}
