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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Puzzlev2 {

  enum Operation {
    AT,
    BETWEEN,
    FROM,
    LOW,
    HIGH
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
  
  public static Coord resolve(String sub, Multimap<String, Rule> rules, Set<String> followed, Map<String, Coord> positions) {
    //System.out.println("resolve: " + sub);
    if (positions.containsKey(sub)) {
      return positions.get(sub);
    }
    if (followed.contains(sub)) return null;

    //System.out.println("Looking for " + sub);
    Collection<Rule> subrules = rules.get(sub);
    List<Coord> results = new ArrayList<>();
    for (Rule rule : subrules) {
      
      Set<String> newFollow = new HashSet<>(followed);
      newFollow.add(sub);
      switch (rule.op) {
        case Operation.AT:
          positions.put(sub, rule.t.c);
          results.add(rule.t.c);
          break;
        case Operation.FROM:
          {
            //System.out.println("\t FROM sub1 = " + rule.t.sub1 );
            Coord target = resolve(rule.t.sub1, rules, newFollow, positions);
            if (target != null) {
              results.add(new Coord(target.x + rule.t.c.x, target.y + rule.t.c.y));
            }
          }
          break;
        case Operation.BETWEEN:
          {
            //System.out.println("\t BETWEEN sub1 = " + rule.t.sub1 + " sub2 = " + rule.t.sub2 );
            //Coord target1 = resolve(rule.t.sub1, rules, newFollow, positions);
            //Coord target2 = resolve(rule.t.sub2, rules, newFollow, positions);
            Coord target1 = positions.get(rule.t.sub1);
            Coord target2 = positions.get(rule.t.sub2);
            if (target1 != null && target2 != null) {
              results.add(new Coord(
                  Math.min(target1.x, target2.x) + Math.abs(target1.x - target2.x) / 2,
                  Math.min(target1.y, target2.y) + Math.abs(target1.y - target2.y) / 2));
            }
          }
          break;
        case Operation.LOW:
          {
            //System.out.println("\t LOW sub1 = " + rule.t.sub1 + " sub2 = " + rule.t.sub2 );
            //Coord target1 = resolve(rule.t.sub1, rules, newFollow, positions);
            //Coord target2 = resolve(rule.t.sub2, rules, newFollow, positions);
            Coord target1 = positions.get(rule.t.sub1);
            Coord target2 = positions.get(rule.t.sub2);
            if (target1 != null && target2 != null) {
              if (target1.x > target2.x || target1.y > target2.y) {
                break;
              }
              results.add(new Coord(
                  target2.x - Math.abs(target2.x - target1.x),
                  target2.y - Math.abs(target2.y - target1.y)));
            }
          }
          break;
        case Operation.HIGH:
          {
            //System.out.println("\t HIGH sub1 = " + rule.t.sub1 + " sub2 = " + rule.t.sub2 );
            //Coord target1 = resolve(rule.t.sub1, rules, newFollow, positions);
            //Coord target2 = resolve(rule.t.sub2, rules, newFollow, positions);
            Coord target1 = positions.get(rule.t.sub1);
            Coord target2 = positions.get(rule.t.sub2);
            if (target1 != null && target2 != null) {
              if (target1.x < target2.x || target1.y < target2.y) {
                break;
              }
              results.add(new Coord(
                  target2.x + Math.abs(target1.x - target2.x),
                  target2.y + Math.abs(target1.y - target2.y)));
            }
          }
          break;
      }
    }

    if (results.isEmpty()) {
      //System.out.println("resolve failed.");
      return null;
    } else {
      positions.put(sub, results.get(0));
      return results.get(0);
    }
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p7/non-working-attempts/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    long answer = 0;
    Multimap<String, Rule> rules = HashMultimap.create();
    Set<String> nodes = new HashSet<>();
    for (String line : lines) {
      Matcher m = null;
      m = AT_PATTERN.matcher(line);
      if (m.find()) {
        rules.put(m.group(1), new Rule(
            m.group(1), 
            Operation.AT, 
            new Target(new Coord(Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))))
        ));
        nodes.add(m.group(1));
        continue;
      }
      m = BETWEEN_PATTERN.matcher(line);
      if (m.find()) {
        rules.put(m.group(1), new Rule(m.group(1), Operation.BETWEEN, new Target(m.group(2), m.group(3))));
        rules.put(m.group(2), new Rule(m.group(2), Operation.LOW, new Target(m.group(1), m.group(3))));
        rules.put(m.group(3), new Rule(m.group(3), Operation.LOW, new Target(m.group(1), m.group(2))));
        rules.put(m.group(2), new Rule(m.group(2), Operation.HIGH, new Target(m.group(1), m.group(3))));
        rules.put(m.group(3), new Rule(m.group(3), Operation.HIGH, new Target(m.group(1), m.group(2))));
        nodes.add(m.group(1));
        nodes.add(m.group(2));
        nodes.add(m.group(3));
        continue;
      }
      m = FROM_PATTERN.matcher(line);
      if (m.find()) {
        rules.put(m.group(1), new Rule(
            m.group(1),
            Operation.FROM,
            new Target(m.group(4), new Coord(Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))))
        ));
        rules.put(m.group(4), new Rule(
            m.group(4),
            Operation.FROM,
            new Target(m.group(1), new Coord(-Integer.parseInt(m.group(2)), -Integer.parseInt(m.group(3))))
        ));
        nodes.add(m.group(1));
        nodes.add(m.group(4));
        continue;
      }
      System.out.println("Failed to parse rule: " + line);
    }
    
/*   for (Rule r : rules.values())
      if (r.op == Operation.LOW)
        System.out.println(r);   */  

    Map<String, Coord> positions = new HashMap<>();
    for (int i = 0; i < 10; i++) {
      System.out.println("Positions: " + positions.size() + " of " + nodes.size());
      for (String sub : nodes) {
        if (positions.containsKey(sub)) continue;

        resolve(sub, rules, new HashSet<>(), positions);
      }
    }
    /*for (Rule rule : rules)
      System.out.println(rule);*/

    // BDVK is -112,+71 from X
   // rules.put("X", new Rule("X", Operation.FROM, new Target("BDVK", new Coord(112, -71))));
    //Coord c = resolve("X", rules, Set.of(), positions);
    
    Coord c = positions.get("X");
    System.out.println("answer is " + c);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
