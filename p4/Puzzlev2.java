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

  public static boolean reallyMatch(String candidate, String s) {
    for (int j = 0; j < candidate.length(); j++) {
      char test = candidate.charAt(j);
      if (test == '.') test = '?';
      for (int k = j; k < s.length(); k += candidate.length()) {
        char c = s.charAt(k);
        if (c == '?') continue;
        if (test != '?' && test != c) {
          return false;
        }
        test = c;
      }
    }
    return true;
  }

  public static boolean verifyCandidate(String s, String candidate) {
    for (int i = 0; i < s.length(); i++) {
      int ci = i % candidate.length();
      char sc = s.charAt(i);
      char cc = candidate.charAt(ci);
      if (cc == '?') continue;
      if (sc == '?') continue;
      if (cc != sc) return false;
    }
    return true;
  }

  public static long calculate(String s) {
    for (int i = 1; i <= s.length(); i++) {
      String candidate = s.substring(0, i);
      if (verifyCandidate(s, candidate)) {
        if (reallyMatch(candidate, s)) {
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
    StringBuilder sb = new StringBuilder();
    for (String line : lines) {
      sb.append(line);
    }
    String s = sb.toString();
    answer += calculate(s);
    
    System.out.println("answer is " + answer);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
