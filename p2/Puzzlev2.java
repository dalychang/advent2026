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
    final List<String> lines = Helper.loadFile("_main/p2/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();

    Map<Character, Integer> indexMap = new HashMap<>();
    indexMap.put('r', 0);
    indexMap.put('o', 1);
    indexMap.put('y', 2);
    indexMap.put('g', 3);
    indexMap.put('b', 4);
    indexMap.put('v', 5);

    int[][] distances = new int[6][6];
    for (int i = 0; i < 6; i++) {
      for (int j = 0; j < 6; j++) {
        if (i < j) {
          distances[i][j] = j - i;
        } else {
          distances[i][j] = j - i + 6;
        }
      }
    }

    long answer = 0;
    String line = lines.get(0);
    int[] lettersCount = new int[6];
    for (int i = 0; i < line.length(); i++) {
      lettersCount[indexMap.get(line.charAt(i))] += 1;
    }

    int position = 0;
    for (int i = 0; i < line.length(); i++) {
      for (int j = 0; j < 6; j++) {
        int indexCheck = (position - j + 6) % 6;
        if (lettersCount[indexCheck] > 0) {
          lettersCount[indexCheck]--;
          int score = distances[position][indexCheck];
          answer += score;
          position = indexCheck;
          break;
        }
      } 
    }
    
    System.out.println("answer is " + answer);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
