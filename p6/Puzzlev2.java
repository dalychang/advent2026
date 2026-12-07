package dev.advent;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Puzzlev2 {
  public static Pattern LINE_PATTERN = Pattern.compile("(\\d+)-(.*)");

  record Pair(int a, int b) {}
  record Coord(int x, int y) {}
  
  /*public static Coord ONE = new Coord(11, 20);
  public static Coord TWO = new Coord(10, 22);
  public static Coord THREE = new Coord(12, 20);
  public static int TARGET = 7;*/

  public static Coord ONE = new Coord(47, 30);
  public static Coord TWO = new Coord(29, 59);
  public static Coord THREE = new Coord(56, 35);
  public static int TARGET = 2026;

  public static void calculate(int in, Multimap<Integer, Integer> linksMap, Map<Pair, Integer> minDistances) {
    minDistances.put(new Pair(in, in), 0);
    Set<Integer> seen = new HashSet<>();
    Queue<Integer> toVisit = new LinkedList<>();
    int currentDistance = 0;
    Set<Integer> nextBatch = new HashSet<>();
    nextBatch.add(in);
    seen.add(in);

    while (!nextBatch.isEmpty()) {
      Set<Integer> newBatch = new HashSet<>();
      for (Integer key : nextBatch) {
        minDistances.put(new Pair(in, key), currentDistance);
        for (int nextKey : linksMap.get(key)) {
          if (seen.contains(nextKey)) continue;
          newBatch.add(nextKey);
          seen.add(nextKey);
        }
      }
      currentDistance++;
      nextBatch = newBatch;
    }
  }

  public static int calcOrthoDistance(Coord a, Coord b) {
    return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
  }

  public static int max(int a, int b, int c) {
    return Math.max(a, Math.max(b, c));
  }

  public static int min(int a, int b, int c) {
    return Math.min(a, Math.min(b, c));
  }

  public static void iterate(Coord c, Map<Pair, Integer> minDistances, Map<Integer, Coord> coords, Multimap<Integer, Integer> linksMap, int spacing) {
    Map<Integer, Integer> allDistances = new HashMap<>();
    for (int key : coords.keySet()) {
      allDistances.put(key, calcOrthoDistance(c, coords.get(key)));
    }

    List<Integer> keys = new ArrayList<>();

    for (int key : linksMap.keySet()) {
      boolean allClear = true;
      for (int dk : allDistances.keySet()) {
        int dist = minDistances.get(new Pair(key, dk)) * spacing;
        if (dist != allDistances.get(dk)) {
          allClear = false;
          break;
        }
      }
      if (allClear) {
        keys.add(key);
      }
    }
    
    if (keys.size() == 1) {
      coords.put(keys.get(0), c);
    }
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p6/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    long answer = 0;
    Multimap<Integer, Integer> linksMap = HashMultimap.<Integer, Integer>create();
    for (String line : lines) {
      Matcher m = LINE_PATTERN.matcher(line);
      if (m.find()) {
        int key = Integer.parseInt(m.group(1));
        String[] links = m.group(2).split(",");
        for (String link : links) {
          int value = Integer.parseInt(link);
          linksMap.put(key, value);
          linksMap.put(value, key);
        }
      }
    }

    Map<Integer, Integer> distances = new HashMap<>();
    Map<Pair, Integer> minDistances = new HashMap<>();
    int i = 1;
    for (int key : linksMap.keySet()) {
      System.out.println("Working on " + i++ + " of " + linksMap.keySet().size());
      calculate(key, linksMap, minDistances);
    }

    int spacing = calcOrthoDistance(ONE, TWO) / minDistances.get(new Pair(1, 2));

    System.out.println("Spacing: " + spacing);
    
    BiMap<Integer, Coord> coords = HashBiMap.create();

    coords.put(1, ONE);
    coords.put(2, TWO);
    coords.put(3, THREE);

    i = 1;
    while (coords.size() != linksMap.keySet().size() && i < 8) {
      System.out.println("Iter " + i++ + " - coords: " + coords.size() + " total: " + linksMap.keySet().size());
      int minX = Integer.MAX_VALUE;
      int minY = Integer.MAX_VALUE;
      int maxX = Integer.MIN_VALUE;
      int maxY = Integer.MIN_VALUE;

      for (Coord c : coords.values()) {
        minX = Math.min(minX, c.x);
        minY = Math.min(minY, c.y);
        maxX = Math.max(maxX, c.x);
        maxY = Math.max(maxY, c.y);
      }

      for (int x = minX - 1; x <= maxX + 1; x++) {
        for (int y = minY - 1; y <= maxY + 1; y++) {
          Coord c = new Coord(x, y);
          if (coords.inverse().containsKey(c)) continue;

          iterate(c, minDistances, coords, linksMap, spacing);
        }
      }
    }

    System.out.println("answer is " + coords.get(TARGET));
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
