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

public class Puzzlev2 {
  
  public static long calculate(char[][] map, int x1, int y1, int x2, int y2) {
    long answer = 0;
    for (int i = 0; i < y2 - y1; i++) {
      if (map[x2 - i][y2] == '#' && map[x1][y2 - i] == '#' && map[x2][y1 + i] == '#' && map[x1 + i][y1] == '#') {
        answer++;
      }
    }
    return answer;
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
          answer += calculate(map, x1, y1, x2, y2);
        }
      }
    }

    System.out.println("answer is " + answer);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
