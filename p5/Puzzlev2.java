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
  
  public static String calculate(String s, String action) {
    if (action.equals("[oct]")) {
      int digitValue = Integer.parseInt(s);
      String sValue = Integer.toString(digitValue, 8);
      if (sValue.length() > 4) {
        return s;
      } else {
        return sValue;
      }
    } else if (action.equals("[bksp]")) {
      if (s.length() <= 1) {
        return "0";
      } else {
        return s.substring(0, s.length() - 1);
      }
    } else if (action.length() == 6) {
      String digit1 = action.charAt(1) + "";
      String digit2 = action.charAt(4) + "";
      return s.replaceAll(digit1, digit2);
    } else if (action.length() == 4) {
      String digit = action.substring(2, 3);
      String op = action.substring(1, 2);
      int value = Integer.parseInt(s);
      int digitValue = Integer.parseInt(digit);
      if (op.equals("/")) {
        value /= digitValue;
      } else {
        value *= digitValue;
      }
      String sValue = value + "";
      if (sValue.length() > 4) {
        return s;
      } else {
        return sValue;
      }
    } else {
      if (s.length() >= 4) return s;
      String digit = action.substring(1, 2);
      if (s.equals("0")) {
        return digit;
      } else {
        return s + digit;
      }
    }
  }

  public static Set<String> generate(String in, List<String> partsList, int iterLeft) {

    if (iterLeft <= 0) return Set.of(in);

    Set<String> outputs = new HashSet<>();

    for (int i = 0; i < partsList.size(); i++) {
      String intermediate = calculate(in, partsList.get(i));
      outputs.addAll(generate(intermediate, partsList, iterLeft - 1));
    }

    return outputs;
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p5/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    String line = lines.get(0);
    String[] parts = line.split(" ");
    List<String> partsList = List.of(parts);
    Set<String> outputs = new HashSet<>();
    for (int i = 0; i <= 8; i++) {
      outputs.addAll(generate("0", partsList, i));
    }
    System.out.println("Initial set: " + outputs.size());

    Set<String> remains = new HashSet<>();
    remains.addAll(outputs);
    while (!remains.isEmpty()) {
      Set<String> toRemove = new HashSet<>();
      Set<String> toAdd = new HashSet<>();
      for (String s : remains) {
        toRemove.add(s);
        Set<String> inter = generate(s, partsList, 1);
        for (String t : inter) {
          if (!outputs.contains(t)) {
            toAdd.add(t);
          }
        }
      }
      System.out.println("Add: " + toAdd.size() + " remove: " + toRemove.size());
      remains.removeAll(toRemove);
      remains.addAll(toAdd);
      outputs.addAll(toAdd);
    }
    
    long answer = 0;
    for (String s : outputs) {
      answer += Integer.parseInt(s);
    }

    System.out.println("answer is " + answer);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
