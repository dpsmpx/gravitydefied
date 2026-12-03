package org.happysanta.gd.Levels;

import java.io.IOException;
import java.io.InputStream;

public class Reader {
    public static LevelHeader readHeader(InputStream in)throws IOException{
        try(InputStream source=in){
            return MrgValidator.readHeader(MrgValidator.readBounded(source));
        }
    }
}
