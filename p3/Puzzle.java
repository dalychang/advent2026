package dev.advent;

import java.time.Clock;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Puzzle {
  
  public static long calculate(String s) {
    return 1;
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p3/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();

    long answer = 0;
    char[][] map = Helper.readCharGrid(lines);
    for (int y1 = 0; y1 < map.length; y1++) {
      for (int x1 = 0; x1 < map[0].length; x1++) {
        for (int d = 1; d < Math.min(map.length, map[0].length) - Math.max(x1, y1); d++) {
          int x2 = x1 + d;
          int y2 = y1 + d;
          if (map[x2][y2] == '#' && map[x1][y2] == '#' && map[x2][y1] == '#' && map[x1][y1] == '#') {
            answer++;
          }
        }
      }
    }

    System.out.println("answer is " + answer);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
