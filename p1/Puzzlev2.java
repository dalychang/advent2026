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
  
  public static long calculate(String s) {
    return 1;
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p1/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    Map<Integer, Integer> counts = new HashMap<>();

    for (String line : lines) {
      Integer key = Integer.parseInt(line);
      counts.putIfAbsent(key, 0);
      counts.put(key, counts.get(key) + 1);
    }

    long answer = 1;
    for (int i = 0; i < 3; i++) {
      int minSeen = Integer.MAX_VALUE;
      int minKey = 0;
      for (Integer key : counts.keySet()) {
        if (counts.get(key) < minSeen) {
          minSeen = counts.get(key);
          minKey = key;
        }
      }
      answer *= minKey;

      counts.remove(minKey);
    }
    
    System.out.println("answer is " + answer);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
