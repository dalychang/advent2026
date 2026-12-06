package dev.advent;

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

public class Puzzle {
  public static Pattern LINE_PATTERN = Pattern.compile("(\\d+)-(.*)");

  record Pair(int a, int b) {}

  public static void calculate(int in, Multimap<Integer, Integer> linksMap, Map<Pair, Integer> minDistances) {
    minDistances.put(new Pair(in, in), 0);
    Set<Integer> seen = new HashSet<>();
    Queue<Integer> toVisit = new LinkedList<>();
    int currentDistance = 0;
    Set<Integer> nextBatch = new HashSet<>();
    nextBatch.add(in);
    while (!nextBatch.isEmpty()) {
      toVisit.addAll(nextBatch);
      nextBatch.clear();
      while (!toVisit.isEmpty()) {
        int key = toVisit.remove();
        seen.add(key);
        for (int nextKey : linksMap.get(key)) {
          if (seen.contains(nextKey)) continue;
          Pair p = new Pair(in, nextKey);
          minDistances.put(p, currentDistance);
          nextBatch.add(nextKey);
        }
      }
      currentDistance++;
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
      System.out.println("Working on " + i++ + " of " + linksMap.size());
      calculate(key, linksMap, minDistances);
    }
    
    int minDistance = Integer.MAX_VALUE;
    int minKey = -1;
    for (int key : linksMap.keySet()) {
      int totalDistance = 0;
      for (int target : linksMap.keySet()) {
        Pair p = new Pair(key, target);
        int dist = minDistances.get(p);
        totalDistance += dist;
      }
      if (totalDistance < minDistance) {
        minDistance = totalDistance;
        minKey = key;
      }
    }

    System.out.println("answer is " + minKey);
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
