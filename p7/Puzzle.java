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

  enum Operation {
    AT,
    BETWEEN,
    FROM
  };

  record Coord(int x, int y) {}
  record Target(String sub1, Coord c, String sub2) {
    public Target(String sub1, String sub2) {
      this(sub1, null, sub2);
    }
    public Target(Coord c) {
      this(null, c, null);
    }
    public Target(String sub1, Coord c) {
      this(sub1, c, null);
    }
  }
  record Rule(String sub, Operation op, Target t) {}

  static Pattern AT_PATTERN = Pattern.compile("(\\w+) is at (\\-?\\d+),(\\-?\\d+)");
  static Pattern FROM_PATTERN = Pattern.compile("(\\w+) is ([\\-\\+]?\\d+),([\\-\\+]?\\d+) from (\\w+)");
  static Pattern BETWEEN_PATTERN = Pattern.compile("(\\w+) is between (\\w+) and (\\w+)");
  
  public static Coord resolve(String sub, Map<String, Rule> rules) {
    Rule rule = rules.get(sub);
    switch (rule.op) {
      case Operation.AT:
        return rule.t.c;
      case Operation.FROM:
        {
          Coord target = resolve(rule.t.sub1, rules);
          return new Coord(target.x + rule.t.c.x, target.y + rule.t.c.y);
        }
      case Operation.BETWEEN:
        {
          Coord target1 = resolve(rule.t.sub1, rules);
          Coord target2 = resolve(rule.t.sub2, rules);
          return new Coord(
            Math.min(target1.x, target2.x) + Math.abs(target1.x - target2.x) / 2,
            Math.min(target1.y, target2.y) + Math.abs(target1.y - target2.y) / 2);
        }
    }
    System.out.println("resolve failed.");
    return null;
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p7/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    long answer = 0;
    Map<String, Rule> rules = new HashMap<>();
    for (String line : lines) {
      Matcher m = null;
      m = AT_PATTERN.matcher(line);
      if (m.find()) {
        rules.put(m.group(1), new Rule(
            m.group(1), 
            Operation.AT, 
            new Target(new Coord(Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))))
        ));
        continue;
      }
      m = BETWEEN_PATTERN.matcher(line);
      if (m.find()) {
        rules.put(m.group(1), new Rule(m.group(1), Operation.BETWEEN, new Target(m.group(2), m.group(3))));
        continue;
      }
      m = FROM_PATTERN.matcher(line);
      if (m.find()) {
        rules.put(m.group(1), new Rule(
            m.group(1),
            Operation.FROM,
            new Target(m.group(4), new Coord(Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))))
        ));
        continue;
      }
      System.out.println("Failed to parse rule: " + line);
    }
    
    /*for (Rule rule : rules)
      System.out.println(rule);*/

    Coord c = resolve("SHOVEL", rules);
    
    System.out.println("answer is " + c);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
