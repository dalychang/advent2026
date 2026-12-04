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
  public static List<Character> ALL_LETTERS = List.of('r', 'o', 'y', 'g', 'b', 'v');

  public static String makeChunk(char c) {
    return "(" + c + "|\\?)";
  }

  public static List<String> generateRegex(String input) {
    List<String> outputs = new ArrayList<>();

    char c = input.charAt(0);
    List<String> remaining = input.length() == 1 ? List.of() : generateRegex(input.substring(1));
    if (c == '?') {
      for (char d : ALL_LETTERS) {
        String chunk = makeChunk(d);
        for (String r : remaining) {
          outputs.add(chunk + r);
        }
        if (remaining.isEmpty()) {
          outputs.add(chunk);
        }
      }
    } else {
      String chunk = makeChunk(c);
      for (String r : remaining) {
        outputs.add(chunk + r);
      }
      if (remaining.isEmpty()) {
        outputs.add(chunk);
      }
    }
    return outputs;
  }

  public static long calculate(String s) {
    for (int i = 1; i <= s.length(); i++) {
      int pad = i - (s.length() % i);
      String s2 = s + "?".repeat(pad);
      List<String> candidates = generateRegex(s2.substring(0, i));
      for (String candidate : candidates) {
        Pattern p = Pattern.compile("(" + candidate + ")+");
        Matcher m = p.matcher(s2);
        if (m.matches()) {
          return i;
        }
      }
    }

    return 0;
  }

  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p4/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    long answer = 0;
    for (String line : lines) {
      answer += calculate(line);
    }
    
    System.out.println("answer is " + answer);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
