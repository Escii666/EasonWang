package core;

import edu.princeton.cs.algs4.In;
import edu.princeton.cs.algs4.Out;
import java.io.File;

public class SaveManager {
    private static final String SAVE_FILE = "save.txt";

    public static class SaveData{
        public final long seed;
        public final String moves;
        public SaveData(long seed, String moves) {
            this.seed = seed;
            this.moves = moves;
        }
    }

    public static boolean hasSave(){
        return new File(SAVE_FILE).exists();
    }

    public static void save(long seed, String moves){
        Out out = new Out(SAVE_FILE);
        out.println(seed);
        out.println(moves);
        out.close();
    }

    public static SaveData load(){
        In in = new In(SAVE_FILE);
        long seed = Long.parseLong(in.readLine().trim());
        String moves = "";
        if(in.hasNextLine()){
            String line = in.readLine();
            if(line!=null){
                moves = line.trim();
            }
        }
        in.close();
        return new SaveData(seed, moves);
    }
}
