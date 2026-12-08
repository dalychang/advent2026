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
  
  static Pattern SEED_PATTERN = Pattern.compile("Seed: (\\w+)\\s*");
  static Pattern PW_START_PATTERN = Pattern.compile("Password start: (\\d+)\\s*");
  static Pattern PW_LENGTH_PATTERN = Pattern.compile("Password length: (\\d+)\\s*");
  
  public static long calculate(String s) {
    return 1;
  }

  public static String matchIt(String s, Pattern p) {
    Matcher m = p.matcher(s);
    if (!m.find()) return null;
    return m.group(1);
  }

  public static String run(String s, int iter) {
    return s + new StringBuilder(s.substring(iter, iter + iter + 1)).reverse().toString();
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p8/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    String seed = matchIt(lines.get(0), SEED_PATTERN);
    int passwordStart = Integer.parseInt(matchIt(lines.get(1), PW_START_PATTERN));
    int passwordLength = Integer.parseInt(matchIt(lines.get(2), PW_LENGTH_PATTERN));

    System.out.println("Seed: " + seed);
    System.out.println("Start: " + passwordStart);
    System.out.println("Length: " + passwordLength);

    String s = seed;
    int count = 0;
    while (s.length() < (passwordStart + passwordLength)) {
      s = run(s, count++);
    }
    
    System.out.println("answer is " + s.substring(passwordStart - 1, passwordStart + passwordLength - 1));
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}