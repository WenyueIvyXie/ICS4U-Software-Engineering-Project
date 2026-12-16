/**
 * Immutable description of a box category: its identity character and
 * fixed floor dimensions.
 *
 * @param id     single-character type identifier (shown as the box label)
 * @param length footprint along the X axis
 * @param width  footprint along the Y axis
 * @param height vertical height (used to validate truck capacity)
 * */
public record BoxType(char id, int length, int width, int height) {
}