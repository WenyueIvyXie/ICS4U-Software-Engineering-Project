# ICS4U-Software-Engineering-Project
Your group should copy both `src/DisplaySystem.java`
and `src/ViewPanel.java` from this project, then adapt them to fit your project specifications.

Once your parser for the input files has built the box types and warehouses, connect them to the display like this (adjust the model types to match your project):

```java
DisplaySystem display = new DisplaySystem();
display.setBoxTypes(types);
display.setWarehouses(warehouses);
display.start();
```
Note that warehouses contain boxes and trucks, the latter of which may also contain boxes. For compatibility, ArrayLists in the project have the "List" type, which means that casting rules are likely in your favor. Our project also stores BoxTypes as records, which can be compared to constant objects.

### Claire's group
The flow of data in both of our projects are similar; in ours, we've got both a file for data (all warehouses, trucks, and boxes), as well as a file for types. Since formatting is likely different, you might need to tweak the parsing in your main file, or whichever separate file you use for parsing. 

Our project stores BoxTypes in an ArrayList for easy access when we generate the colors for each type. I do no believe that it's possible to loop through a HashMap, though it should be possible to create a for-each loop to visit each box type. This way, you may be able to build the colors and set sizes for each box type. If you choose not to do this, you may have to directly collect the types from the file containing them (is simpler, but may duplicate code). 

### Myron's group
Your input format is different, so you'll have to modify the parsing and setters slightly. The main difference is just that your project starts new pieces of data on a new line. 

I'm not sure about how you've managed type collection, though it should be trivial if using an ordered data type. 

### Ethan's group
I'm not 100% sure about your set up either, though it should be relatively simple as long as parsed data is stored in ordered formats (or in objects which are themselves stored in ordered formats).