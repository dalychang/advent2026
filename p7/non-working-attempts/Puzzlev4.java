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

public class Puzzlev4 {

  enum Operation {
    AT,
    BETWEEN,
    FROM,
    END,
    IS,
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
    public Target(String sub) {
      this(sub, null, null);
    }
  }
  record Rule(String sub, Operation op, Target t) {
    @Override
    public String toString() {
      switch (op) {
        case Operation.AT:
          return sub + " is at " + t.c.x + "," + t.c.y;
        case Operation.IS:
          return sub + " is " + t.sub1;
        case Operation.FROM:
          return sub + " is " + t.c.x + "," + t.c.y + " from " + t.sub1;
        case Operation.BETWEEN:
          return sub + " is between " + t.sub1 + " and " + t.sub2;
        case Operation.END:
          return sub + " and " + t.sub2 + " surround " + t.sub1;  
      }
      return "error";
    }
  }

  static Pattern AT_PATTERN = Pattern.compile("(\\w+) is at (\\-?\\d+),(\\-?\\d+)");
  static Pattern FROM_PATTERN = Pattern.compile("(\\w+) is ([\\-\\+]?\\d+),([\\-\\+]?\\d+) from (\\w+)");
  static Pattern BETWEEN_PATTERN = Pattern.compile("(\\w+) is between (\\w+) and (\\w+)");
  
  public static Coord resolve(String sub, Multimap<String, Rule> rules, Map<String, Coord> positions) {
    //System.out.println("Looking for " + sub);
    Collection<Rule> subrules = rules.get(sub);
    List<Coord> results = new ArrayList<>();
    for (Rule rule : subrules) {
      switch (rule.op) {
        case Operation.AT:
          positions.put(sub, rule.t.c);
          results.add(rule.t.c);
          //System.out.println("\t sub = " + sub + " AT");
          System.out.println("\t" + rule);
          break;
        case Operation.IS:
          {
            Coord target = positions.get(rule.t.sub1);
            if (target != null) {
              //System.out.println("\t sub = " + sub + " IS sub1 = " + rule.t.sub1);
              System.out.println("\t" + rule);
              positions.put(sub, target);
              results.add(new Coord(target.x, target.y));
            }
          }
          break;  
        case Operation.FROM:
          {
            //System.out.println("\t FROM sub1 = " + rule.t.sub1 );
            //Coord target = resolve(rule.t.sub1, rules, positions);
            Coord target = positions.get(rule.t.sub1);
            if (target != null) {
              System.out.println("\t" + rule);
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
              //System.out.println("\t sub = " + sub + " BETWEEN sub1 = " + rule.t.sub1 + " sub2 = " + rule.t.sub2 );
              System.out.println("\t" + rule);
              results.add(new Coord(
                  Math.min(target1.x, target2.x) + Math.abs(target1.x - target2.x) / 2,
                  Math.min(target1.y, target2.y) + Math.abs(target1.y - target2.y) / 2));
            }
          }
          break;
        case Operation.END:
          {
            //System.out.println("\t END sub1 = " + rule.t.sub1 + " sub2 = " + rule.t.sub2 );
            //Coord target1 = resolve(rule.t.sub1, rules, newFollow, positions);
            //Coord target2 = resolve(rule.t.sub2, rules, newFollow, positions);
            Coord target1 = positions.get(rule.t.sub1); // A
            Coord target2 = positions.get(rule.t.sub2); // C

            if (target1 != null && target2 != null) {
              System.out.println("\t" + rule);
              int x = (target1.x > target2.x) ? target1.x + (target1.x - target2.x) : target1.x - (target2.x - target1.x);
              int y = (target1.y > target2.y) ? target1.y + (target1.y - target2.y) : target1.y - (target2.y - target1.y);
              Coord target = new Coord(x, y);
              results.add(target);
            }
          }
          break;
      }
    }

    if (results.isEmpty()) {
      //System.out.println("resolve failed.");
      return null;
    } else if (results.size() > 1) {
      System.out.println(results);
      return results.get(0);
    } else {  
      positions.put(sub, results.get(0));
      return results.get(0);
    }
  }

  public static void printSub(String sub, Map<String, Coord> positions) {
    System.out.println(sub + ": " + positions.get(sub));
  }

  public static Set<String> formatList(Set<String> values, Map<String, Coord> positions) {
    Set<String> set = new HashSet<>();
    for (String v : values) {
      if (positions.containsKey(v)) {
        set.add("*" + v + "*");
      } else {
        set.add(v);
      }
    }
    return set;
  }

  public static void addBetween(String sub, String t1, String t2, Multimap<String, Rule> rules) {
    rules.put(sub, new Rule(sub, Operation.BETWEEN, new Target(t1, t2)));
    rules.put(t1, new Rule(t1, Operation.END, new Target(sub, t2)));
    rules.put(t2, new Rule(t2, Operation.END, new Target(sub, t1)));
  }

  public static void addIs(String t1, String t2, Multimap<String, Rule> rules) {
    rules.put(t1, new Rule(
        t1,
        Operation.IS,
        new Target(t2)
    ));
    rules.put(t2, new Rule(
        t2,
        Operation.IS,
        new Target(t1)
    ));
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
        addBetween(m.group(1), m.group(2), m.group(3), rules);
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

    System.out.println("Parsed Rules size: " + rules.size());
    Map<String, Integer> nodeCounts = new HashMap<>();
    for (String k : nodes) {
      nodeCounts.putIfAbsent(k, 0);
    }
    for (Rule r : rules.values()) {
      nodeCounts.put(r.sub, nodeCounts.get(r.sub) + 1);
      if (r.t.sub1 != null)
        nodeCounts.put(r.t.sub1, nodeCounts.get(r.t.sub1) + 1);
      if (r.t.sub2 != null)
        nodeCounts.put(r.t.sub2, nodeCounts.get(r.t.sub2) + 1);
    }
    Set<String> nodesToRemove = new HashSet<>();
    for (String key : nodeCounts.keySet()) {
      if (key.equals("X")) continue;
      if (nodeCounts.get(key) == 1) {
        Rule r = rules.get(key).isEmpty() ? null : rules.get(key).iterator().next();
        if (r != null && r.op != Operation.AT) {
          rules.removeAll(key);
          System.out.println(r);
        } else {
          nodesToRemove.add(key);
        }
      }
    }
    Multimap<String, Rule> newRules = HashMultimap.create();
    newRules.putAll(rules);
    for (String key : rules.keySet()) {
      if (key.equals("X")) continue;
      for (Rule r : rules.get(key)) {
        if (nodesToRemove.contains(r.t.sub1) || nodesToRemove.contains(r.t.sub2)) {
          System.out.println(r);
          continue;
        }
        newRules.put(key, r);
      }
    }
    rules = newRules;

    System.out.println("Rules size: " + rules.size());
    int ruleCount = 0;
    int iter = 1;
    while (ruleCount != rules.size()) {
      System.out.println("Merging iter " + iter++);
      Multimap<String, Rule> additionalRules = HashMultimap.create();
      for (String sub : nodes) {
        List<Rule> rc = new ArrayList<>();
        for (Rule rf: rules.get(sub)) {
          if (rf.op == Operation.BETWEEN) {
            rc.add(rf);
          }
        }

        if (rc.size() >= 2) {
          for (int i = 0; i < rc.size(); i++) {
            for (int j = i; j < rc.size(); j++) {
              Map<String, Integer> countsMap = new HashMap<>();
              countsMap.putIfAbsent(rc.get(i).t.sub1, 0);
              countsMap.putIfAbsent(rc.get(i).t.sub2, 0);
              countsMap.putIfAbsent(rc.get(j).t.sub1, 0);
              countsMap.putIfAbsent(rc.get(j).t.sub2, 0);
              countsMap.put(rc.get(i).t.sub1, countsMap.get(rc.get(i).t.sub1) + 1);
              countsMap.put(rc.get(i).t.sub2, countsMap.get(rc.get(i).t.sub2) + 1);
              countsMap.put(rc.get(j).t.sub1, countsMap.get(rc.get(j).t.sub1) + 1);
              countsMap.put(rc.get(j).t.sub2, countsMap.get(rc.get(j).t.sub2) + 1);

              if (countsMap.size() != 3) continue;

              String common = null;
              for (String k : countsMap.keySet()) {
                if (countsMap.get(k) == 2) {
                  common = k;
                }
              }
              countsMap.remove(common);

              List<String> keys = new ArrayList<>(countsMap.keySet());
              additionalRules.put(keys.get(0), new Rule(
                  keys.get(0),
                  Operation.IS,
                  new Target(keys.get(1))
              ));
              additionalRules.put(keys.get(1), new Rule(
                  keys.get(1),
                  Operation.IS,
                  new Target(keys.get(0))
              ));
            }
          }
          //System.out.println(sub);
        }
      }

      ruleCount = rules.size();
      rules.putAll(additionalRules);
      System.out.println("Rules size: " + rules.size());
    }

    // Add IS for FROM rules
    Multimap<String, Rule> additionalRules = HashMultimap.create();
    for (String key : rules.keySet()) {
      List<Rule> tr = new ArrayList<>();
      for (Rule r : rules.get(key)) {
        if (r.op == Operation.FROM) {
          tr.add(r);
        }
      }
      for (int i = 0; i < tr.size(); i++) {
        for (int j = i; j < tr.size(); j++) {
          Rule r1 = tr.get(i);
          Rule r2 = tr.get(j);
          if (r1.t.c != r2.t.c) continue;
          addIs(r1.t.sub1, r2.t.sub1, additionalRules);
        }
      }
    }
    rules.putAll(additionalRules);

    //additionalRules.clear();

    System.out.println("Rules size: " + rules.size());
    Multimap<Set<String>, String> pairs = HashMultimap.create();
    for (Rule r: rules.values()) {
      if (r.op != Operation.BETWEEN) continue;
      pairs.put(Set.of(r.t.sub1, r.t.sub2), r.sub);
    }

    for (Set<String> set : pairs.keySet()) {
      List<String> eq = new ArrayList<>(pairs.get(set));
      for (int i = 0; i < eq.size(); i++) {
        for (int j = i; j < eq.size(); j++) {
          if (eq.get(i) != eq.get(j)) {
            rules.put(eq.get(i), new Rule(
                eq.get(i),
                Operation.IS,
                new Target(eq.get(j))
            ));
            rules.put(eq.get(j), new Rule(
                eq.get(j),
                Operation.IS,
                new Target(eq.get(i))
            ));
          }
        }
      }
    }

    System.out.println("Rules size: " + rules.size());


    Set<String> seen = new HashSet<>();
{

   Set<String> toSearch = new HashSet<>();
    toSearch.add("X");
    while (!toSearch.isEmpty()) {
      //System.out.println(formatList(toSearch, positions));
      Set<String> nextSet = new HashSet<>();
      for (String s : toSearch) {
        for (Rule r : rules.values()) {
          Set<String> ruleSet = new HashSet<>();
          if (!seen.contains(r.sub)) {
            ruleSet.add(r.sub);
          }
          if (r.t.sub1 != null && !seen.contains(r.t.sub1)) {
            ruleSet.add(r.t.sub1);
          }
          if (r.t.sub2 != null && !seen.contains(r.t.sub2)) {
            ruleSet.add(r.t.sub2);
          }
          if (ruleSet.contains(s)) {
            nextSet.addAll(ruleSet);
          }
        }
      }
      seen.addAll(toSearch);
      toSearch = nextSet;
    }
}

// Remove dupes
/*Multimap<String, Rule> newRules = HashMultimap.create();
newRules.putAll(rules);
for (Rule r : rules.values()) {
  if (r.op == Operation.IS) {
    newRules.putAll(r.t.sub1, newRules.get(r.sub));
    newRules.removeAll(r.sub);

    for (String key : rules.keySet()) {
      Set<Rule> replacements = new HashSet<>();
      for (Rule ir : newRules.get(key)) {
        if (ir.op == Operation.IS) continue;
        Rule nr = ir;
        if (nr.sub.equals(r.sub)) {
          nr = new Rule(r.t.sub1, nr.op, nr.t);
        }
        if (r.sub.equals(nr.t.sub1)) {
          nr = new Rule(nr.sub, nr.op, new Target(r.t.sub1, nr.t.c, nr.t.sub2));
        }
        if (r.sub.equals(nr.t.sub2)) {
          nr = new Rule(nr.sub, nr.op, new Target(nr.t.sub1, nr.t.c, r.t.sub1));
        }
        replacements.add(nr);
      }
      newRules.removeAll(key);
      newRules.putAll(key, replacements);
    }
  }
}
rules = newRules;
System.out.println("Rules size: " + rules.size());
*/
    
/*   for (Rule r : rules.values())
      if (r.op == Operation.LOW)
        System.out.println(r);   */  

    Map<String, Coord> positions = new HashMap<>();
    for (int i = 0; i < 10; i++) {
      System.out.println("Positions: " + positions.size() + " of " + seen.size());
      for (String sub : seen) {
        if (positions.containsKey(sub)) continue;

        resolve(sub, rules, positions);
      }
    }
    /*for (Rule rule : rules)
      System.out.println(rule);*/

    // BDVK is -112,+71 from X
   // rules.put("X", new Rule("X", Operation.FROM, new Target("BDVK", new Coord(112, -71))));
    //Coord c = resolve("X", rules, Set.of(), positions);

{
    seen.clear();
    Set<String> toSearch = new HashSet<>();
    toSearch.add("X");
    while (!toSearch.isEmpty()) {
      System.out.println(formatList(toSearch, positions));
      Set<String> nextSet = new HashSet<>();
      for (String s : toSearch) {
        for (Rule r : rules.values()) {
          Set<String> ruleSet = new HashSet<>();
          if (!seen.contains(r.sub)) {
            ruleSet.add(r.sub);
          }
          if (r.t.sub1 != null && !seen.contains(r.t.sub1)) {
            ruleSet.add(r.t.sub1);
          }
          if (r.t.sub2 != null && !seen.contains(r.t.sub2)) {
            ruleSet.add(r.t.sub2);
          }
          if (ruleSet.contains(s)) {
            nextSet.addAll(ruleSet);
          }
        }
      }
      seen.addAll(toSearch);
      toSearch = nextSet;
    }
}

System.out.println("\nIS rules ");     
for (String key : rules.keySet()) {
  for (Rule r : rules.get(key)) {
    if (r.op == Operation.IS) {
      System.out.println(r);
    }
  }
}


System.out.println("\nKnown values ");     
for (String key : positions.keySet()) {
  System.out.println(key + " is at " + positions.get(key));
  rules.removeAll(key);
}
System.out.println("\nRemaining rules");
for (Rule r : rules.values()) {
  System.out.println("\t" + r);
}
/*
System.out.println("\nUnanswered rules ");     
for (String key : rules.keySet()) {
  if (positions.containsKey(key)) continue;
  for (Rule r : rules.get(key)) {
    System.out.println(r);
  }
}
    */
   /* printSub("QVW", positions);
    printSub("TTJHW", positions);
    printSub("SPCN", positions);
    printSub("TCG", positions);
    printSub("TJ", positions);
    printSub("DCD", positions);
    printSub("BJQNND", positions);
    printSub("SPCN", positions);
    printSub("JTDRJ", positions);
    printSub("BJQNND", positions);*/

    Coord c = positions.get("X");
    System.out.println("answer is " + c);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
