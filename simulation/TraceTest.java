package com.gen5w.launcher;
import java.nio.file.*;
import java.io.File;
public class TraceTest {
    public static void main(String[] args) throws Exception {
        File dir = new File(args[0], "trace");
        if (!dir.mkdir()) throw new AssertionError();
        for (int i=0; i<3200; i++) LauncherTrace.append(dir, 1798500000000L+i, i, "source_radio");
        LauncherTrace.append(dir, 0, 0, "Private label");
        LauncherTrace.append(dir, 1798501000000L, 3400, "home_resume");
        if (dir.listFiles().length != 2) throw new AssertionError("missing rotation");
        for (File f:dir.listFiles()) {
            if (f.length()>49152) throw new AssertionError("limit");
            for (String line : Files.readAllLines(f.toPath()))
                if (!line.matches("[0-9]{13} [0-9]+ (home_resume|source_radio)")) throw new AssertionError(line);
        }
        System.out.println("B5.10 diagnostics rotation, bounds and event format OK");
    }
}
