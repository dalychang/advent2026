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

public class Puzzlev6 {

  enum Operation {
    AT,
    BETWEEN,
    FROM,
    END,
    IS,
  };

  record Sub(String s) {}
  record Coord(int x, int y) {}
  record Target(Sub sub1, Coord c, Sub sub2) {
    public Target(Sub sub1, Sub sub2) {
      this(sub1, null, sub2);
    }
    public Target(Coord c) {
      this(null, c, null);
    }
    public Target(Sub sub1, Coord c) {
      this(sub1, c, null);
    }
    public Target(Sub sub) {
      this(sub, null, null);
    }
  }
  record Rule(Sub sub, Operation op, Target t) {
    @Override
    public String toString() {
      switch (op) {
        case Operation.AT:
          return sub.s + " is at " + t.c.x + "," + t.c.y;
        case Operation.IS:
          return sub.s + " is " + t.sub1.s;
        case Operation.FROM:
          return sub.s + " is " + t.c.x + "," + t.c.y + " from " + t.sub1.s;
        case Operation.BETWEEN:
          return sub.s + " is between " + t.sub1.s + " and " + t.sub2.s;
        case Operation.END:
          return sub.s + " and " + t.sub2.s + " surround " + t.sub1.s;  
      }
      return "error";
    }
  }

  static Pattern AT_PATTERN = Pattern.compile("(\\w+) is at (\\-?\\d+),(\\-?\\d+)");
  static Pattern FROM_PATTERN = Pattern.compile("(\\w+) is ([\\-\\+]?\\d+),([\\-\\+]?\\d+) from (\\w+)");
  static Pattern BETWEEN_PATTERN = Pattern.compile("(\\w+) is between (\\w+) and (\\w+)");

  public static Coord resolve(Sub sub, Multimap<Sub, Rule> rules, Map<Sub, Coord> positions, Set<Sub> seen) {
    if (positions.containsKey(sub)) {
      return positions.get(sub);
    }

    Collection<Rule> subrules = rules.get(sub);
    Set<Sub> newSeen = new HashSet<>(seen);
    newSeen.add(sub);
    for (Rule rule : subrules) {
      if (newSeen.contains(rule.t.sub1)) continue;
      switch (rule.op) {
        case Operation.IS:
          {
            Coord target = resolve(rule.t.sub1, rules, positions, newSeen);
            if (target != null) {
              return target;
            }
          }
          break;  
        case Operation.FROM:
          {
            Coord target = resolve(rule.t.sub1, rules, positions, newSeen);
            if (target != null) {
              return new Coord(target.x + rule.t.c.x, target.y + rule.t.c.y);
            }
          }
      }
    }
    return null;
  }

  public static Coord traverseDelta(Sub current, Sub target, Coord delta, Multimap<Sub, Rule> rules, Map<Sub, Coord> positions, Set<Sub> seen) {
    if (current.equals(target)) {
      return delta;
    }

    Collection<Rule> subrules = rules.get(current);
    Set<Sub> newSeen = new HashSet<>(seen);
    newSeen.add(current);
    for (Rule rule : subrules) {
      if (newSeen.contains(rule.t.sub1)) continue;
      switch (rule.op) {
        case Operation.IS:
          {
            Coord newDelta = traverseDelta(rule.t.sub1, target, delta, rules, positions, newSeen);
            if (newDelta != null) {
              return newDelta;
            }
          }
          break;  
        case Operation.FROM:
          {
            Coord newDelta = traverseDelta(rule.t.sub1, target, new Coord(delta.x + rule.t.c.x, delta.y + rule.t.c.y), rules, positions, newSeen);
            if (newDelta != null) {
              return newDelta;
            }
          }
      }
    }
    return null;
  }

  public static Coord calcMidpoint(Coord p1, Coord p2) {
    int x = Math.min(p1.x, p2.x) + Math.abs(p1.x - p2.x);
    int y = Math.min(p1.y, p2.y) + Math.abs(p1.y - p2.y);
    return new Coord(x, y);
  }

  public static Coord calcEndpoint(Coord p1, Coord mid) {
    int x = mid.x - (p1.x - mid.x);
    int y = mid.y - (p1.y - mid.y);
    return new Coord(x, y);
  }

  public static void implied(Rule rule, Multimap<Sub, Rule> rules, Map<Sub, Coord> positions) {
    Coord target1 = positions.get(rule.t.sub1);
    Coord target2 = positions.get(rule.t.sub2);
    Coord mid = positions.get(rule.sub);

    // Need at least one known point.
    if (mid == null && target1 == null & target2 == null) return;

    Set<Rule> candidates = new HashSet<>();
    for (Rule r : rules.values()) {
      if (r.op != Operation.BETWEEN || r.equals(rule)) {
        continue;
      }

      candidates.add(r);
    }

    for (Rule r : candidates) {
      //System.out.println("\t\t\t candidates: " + candidates.size() + " - " + r);
      Coord delta1 = traverseDelta(rule.t.sub1, r.t.sub1, new Coord(0, 0), rules, positions, Set.of());
      Coord delta2 = traverseDelta(rule.t.sub2, r.t.sub2, new Coord(0, 0), rules, positions, Set.of());
      Coord deltaMid = traverseDelta(rule.sub, r.sub, new Coord(0, 0), rules, positions, Set.of());
      Coord delta1ToMid = traverseDelta(rule.t.sub1, r.sub, new Coord(0, 0), rules, positions, Set.of());
      Coord deltaMidTo1 = traverseDelta(r.sub, rule.t.sub1, new Coord(0, 0), rules, positions, Set.of());

      // Need at least two known deltas.
      int deltaCount = 0;
      if (delta1 != null) deltaCount++;
      if (delta2 != null) deltaCount++;
      if (deltaMid != null) deltaCount++;
      //if (deltaCount > 0)
        //System.out.println("\t\t\t delta count " + deltaCount);
      //if (deltaCount < 2)  continue;

      // This midpoint known and 2 ends point to target
      if (mid != null && delta1 != null && delta2 != null) {
        deltaMid = calcMidpoint(delta1, delta2);
        Coord newPos = new Coord(mid.x + deltaMid.x, mid.y + deltaMid.y);
        positions.put(r.sub, newPos);

      // This one end known and other end + mid point to targets  
      } else if (deltaMid != null && target1 != null && delta2 != null) {
        Coord deltaEnd = calcEndpoint(delta2, deltaMid);
        Coord newPos = new Coord(target1.x + deltaEnd.x, target1.y + deltaEnd.y);
       /* if (positions.containsKey(r.t.sub1)) {
          if (positions.get(r.t.sub1).equals(newPos)) {
            System.out.println("\t\t\t Verified " + r.t.sub1);
          } else {
            System.out.println("\t\t\t Mismatch " + r.t.sub1);
          }
        }*/
        positions.put(r.t.sub1, newPos);

      // This one end known and other end + mid point to targets
      } else if (deltaMid != null && delta1 != null && target2 != null) {
        Coord deltaEnd = calcEndpoint(delta1, deltaMid);
        Coord newPos = new Coord(target2.x + deltaEnd.x, target2.y + deltaEnd.y);
     /*   if (positions.containsKey(r.t.sub2)) {
          if (positions.get(r.t.sub2).equals(newPos)) {
            System.out.println("\t\t\t Verified " + r.t.sub2);
          } else {
            System.out.println("\t\t\t Mismatch " + r.t.sub2);
          }
        }*/
        positions.put(r.t.sub2, newPos);

      // This mid known and ends points to other mid and one end
      } else if (mid != null && delta1ToMid != null && delta2 != null) {
        int dx = Math.min(delta1ToMid.x, delta2.x) + Math.abs(delta1ToMid.x - delta2.x);
        int dy = Math.min(delta1ToMid.y, delta2.y) + Math.abs(delta1ToMid.y - delta2.y);
        Coord dMid = new Coord(mid.x + dx, mid.y + dy);

        int hx = delta1ToMid.x - (delta2.x - delta1ToMid.x);
        int hy = delta1ToMid.y - (delta2.y - delta1ToMid.y);

        Coord newPos = new Coord(mid.x - hx - hx / 2, mid.y - hy - hy / 2);
        if (positions.containsKey(r.t.sub1)) {
          if (positions.get(r.t.sub1).equals(newPos)) {
            System.out.println("\t\t\t Verified " + r.t.sub1);
          } else {
            System.out.println("\t\t\t Mismatch " + r.t.sub1);
          }
        }
        positions.put(r.t.sub1, newPos);

      // This end known and end + mid points to other ends
      } else if (target1 != null && deltaMidTo1 != null && delta2 != null) {
        int dx = delta2.x + deltaMidTo1.x;
        int dy = delta2.y + deltaMidTo1.y;
        Coord dEnd = new Coord(target1.x - dx, target1.y - dy);

        int hx = dEnd.x + dx + (dx / 2);
        int hy = dEnd.y + dx + (dx / 2);

        Coord newPos = new Coord(hx, hy);
        if (positions.containsKey(r.sub)) {
          if (positions.get(r.sub).equals(newPos)) {
            System.out.println("\t\t\t Verified " + r.sub);
          } else {
            System.out.println("\t\t\t Mismatch " + r.sub);
          }
        }
        positions.put(r.sub, newPos);
      }
    }

    // Check stuff centered on midpoint
    Coord targ1 = positions.get(rule.t.sub1);
    Coord targ2 = positions.get(rule.t.sub2);
    if (targ1 != null && targ2 == null) {
      for (Rule r : rules.get(rule.sub)) {
        if (r.op != Operation.BETWEEN || r.equals(rule)) {
          continue;
        }

        Coord delta2 = traverseDelta(rule.t.sub2, r.t.sub2, new Coord(0, 0), rules, positions, Set.of());
        if (delta2 != null) {
          positions.put(r.t.sub1, new Coord(targ1.x - delta2.x, targ1.y - delta2.y));
        }
      }
    }
  }
  
  public static Coord resolve(Sub sub, Multimap<Sub, Rule> rules, Map<Sub, Coord> positions) {
    //System.out.println("Looking for " + sub);
    if (positions.containsKey(sub)) {
      return positions.get(sub);
    }

    Collection<Rule> subrules = rules.get(sub);
    Set<Coord> results = new HashSet<>();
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
            //Coord target = positions.get(rule.t.sub1);
            Coord target = resolve(rule.t.sub1, rules, positions, Set.of(sub));
            if (target != null) {
              //System.out.println("\t sub = " + sub + " IS sub1 = " + rule.t.sub1);
              System.out.println("\t" + rule);
              positions.put(sub, target);
              results.add(target);
            }
          }
          break;  
        case Operation.FROM:
          {
            //System.out.println("\t FROM sub1 = " + rule.t.sub1 );
            //Coord target = resolve(rule.t.sub1, rules, positions);
            //Coord target = positions.get(rule.t.sub1);
            Coord target = resolve(rule.t.sub1, rules, positions, Set.of(sub));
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

            // Look for implied matches.
            implied(rule, rules, positions);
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
      System.out.println("\t\t Problem: " + results);
      //return results.get(0);
      return null;
    } else {
      Coord c = results.iterator().next();
      positions.put(sub, c);
     // rules.removeAll(sub);
      return c;
    }
  }

  public static void printSub(String sub, Map<String, Coord> positions) {
    System.out.println(sub + ": " + positions.get(sub));
  }

  public static Set<String> formatList(Set<Sub> values, Map<Sub, Coord> positions) {
    Set<String> set = new HashSet<>();
    for (Sub v : values) {
      if (positions.containsKey(v)) {
        set.add("*" + v.s + "*");
      } else {
        set.add(v.s);
      }
    }
    return set;
  }

  public static void addBetween(Sub sub, Sub t1, Sub t2, Multimap<Sub, Rule> rules) {
    rules.put(sub, new Rule(sub, Operation.BETWEEN, new Target(t1, t2)));
    rules.put(sub, new Rule(sub, Operation.BETWEEN, new Target(t2, t1)));
    rules.put(t1, new Rule(t1, Operation.END, new Target(sub, t2)));
    rules.put(t2, new Rule(t2, Operation.END, new Target(sub, t1)));
  }

  public static void addIs(Sub t1, Sub t2, Multimap<Sub, Rule> rules) {
    if (t1.equals(t2)) return;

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

  public static void addFrom(Sub t1, Coord c, Sub t2, Multimap<Sub, Rule> rules) {
    if (t1.equals(t2)) return;

    rules.put(t1, new Rule(t1, Operation.FROM, new Target(t2, c)));
    rules.put(t2, new Rule(t2, Operation.FROM, new Target(t1, new Coord(-c.x, -c.y))));
  }

  public static Set<Sub> detectCycle(Sub sub, Multimap<Sub, Rule> rules, Coord delta, Set<Sub> seen, boolean first) {
    if (!first && delta.x == 0 && delta.y == 0) {
      return Set.of(sub);
    }

    Collection<Rule> subrules = rules.get(sub);
    Set<Sub> newSeen = new HashSet<>(seen);
    newSeen.add(sub);

    Set<Sub> results = new HashSet<>();
    for (Rule rule : subrules) {
      if (newSeen.contains(rule.t.sub1)) continue;
      switch (rule.op) {
        case Operation.IS:
          {
            results.addAll(detectCycle(rule.t.sub1, rules, delta, newSeen, false));
          }
          break;  
        case Operation.FROM:
          {
            Coord newDelta = new Coord(delta.x + rule.t.c.x, delta.y + rule.t.c.y);
            results.addAll(detectCycle(rule.t.sub1, rules, newDelta, newSeen, false));
          }
      }
    }
    return results;
  }
  
  public static Rule findFrom(Sub from, Sub to, Multimap<Sub, Rule> rules) {
    for (Rule r : rules.values()) {
      if (r.op != Operation.FROM) continue;
      if (r.sub.equals(from) && r.t.sub1.equals(to)) return r;
    }
    return null;
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p7/non-working-attempts/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    long answer = 0;
    Multimap<Sub, Rule> rules = HashMultimap.create();
    Set<Sub> nodes = new HashSet<>();
    for (String line : lines) {
      Matcher m = null;
      m = AT_PATTERN.matcher(line);
      if (m.find()) {
        Sub sub = new Sub(m.group(1));
        rules.put(sub, new Rule(
            sub, 
            Operation.AT, 
            new Target(new Coord(Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))))
        ));
        nodes.add(sub);
        continue;
      }
      m = BETWEEN_PATTERN.matcher(line);
      if (m.find()) {
        Sub sub = new Sub(m.group(1));
        addBetween(sub, new Sub(m.group(2)), new Sub(m.group(3)), rules);
        nodes.add(sub);
        nodes.add(new Sub(m.group(2)));
        nodes.add(new Sub(m.group(3)));
        continue;
      }
      m = FROM_PATTERN.matcher(line);
      if (m.find()) {
        Sub sub = new Sub(m.group(1));
        addFrom(sub, new Coord(Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))), new Sub(m.group(4)), rules);
        nodes.add(sub);
        nodes.add(new Sub(m.group(4)));
        continue;
      }
      System.out.println("Failed to parse rule: " + line);
    }
    
    System.out.println("Parsed Rules size: " + rules.size());

    int rulesSize = 0;

    while (rulesSize < rules.size()) {
      rulesSize = rules.size();
      System.out.println("Rule Gen Iteration: " + rules.size());

      // Add IS for FROM rules
      Multimap<Sub, Rule> additionalRules = HashMultimap.create();
      for (Sub key : rules.keySet()) {
        List<Rule> tr = new ArrayList<>();
        for (Rule r : rules.get(key)) {
          if (r.op == Operation.FROM) {
            tr.add(r);
          }
        }
        for (int i = 0; i < tr.size(); i++) {
          for (int j = i + 1; j < tr.size(); j++) {
            Rule r1 = tr.get(i);
            Rule r2 = tr.get(j);
            if (!r1.t.c.equals(r2.t.c)) continue;
            addIs(r1.t.sub1, r2.t.sub1, additionalRules);
          }
        }
      }
      rules.putAll(additionalRules);
      System.out.println("After FROM detection size: " + rules.size());

      // Detect same nodes in BETWEEN
      additionalRules.clear();
      for (Sub key : rules.keySet()) {
        List<Rule> tr = new ArrayList<>();
        for (Rule r : rules.get(key)) {
          if (r.op == Operation.BETWEEN) {
            tr.add(r);
          }
        }
        for (int i = 0; i < tr.size(); i++) {
          for (int j = i + 1; j < tr.size(); j++) {
            Rule r1 = tr.get(i);
            Rule r2 = tr.get(j);

            if (r1.t.sub1.equals(r2.t.sub1)) {
              if (!r1.t.sub2.equals(r2.t.sub2)) {
                addIs(r1.t.sub2, r2.t.sub2, additionalRules);
              }
            } else if (r1.t.sub2.equals(r2.t.sub2)) {
              if (!r1.t.sub1.equals(r2.t.sub1)) {
                addIs(r1.t.sub1, r2.t.sub1, additionalRules);
              }
            } else if (r1.t.sub2.equals(r2.t.sub1)) {
              if (!r1.t.sub1.equals(r2.t.sub2)) {
                addIs(r1.t.sub1, r2.t.sub2, additionalRules);
              }
            } else if (r1.t.sub1.equals(r2.t.sub2)) {
              if (!r1.t.sub2.equals(r2.t.sub1)) {
                addIs(r1.t.sub2, r2.t.sub1, additionalRules);
              }
            }
          }
        }
      }
      rules.putAll(additionalRules);
      System.out.println("After BETWEEN detection size: " + rules.size());

      // Detect same nodes in END
      additionalRules.clear();
      for (Sub key : rules.keySet()) {
        List<Rule> tr = new ArrayList<>();
        for (Rule r : rules.get(key)) {
          if (r.op == Operation.END) {
            tr.add(r);
          }
        }
        for (int i = 0; i < tr.size(); i++) {
          for (int j = i + 1; j < tr.size(); j++) {
            Rule r1 = tr.get(i);
            Rule r2 = tr.get(j);
            if (r1.t.sub1.equals(r2.t.sub1)) {
              if (!r1.t.sub2.equals(r2.t.sub2)) {
                addIs(r1.t.sub2, r2.t.sub2, additionalRules);
              }
            } else if (r1.t.sub2.equals(r2.t.sub2)) {
              if (!r1.t.sub1.equals(r2.t.sub1)) {
                addIs(r1.t.sub1, r2.t.sub1, additionalRules);
              }
            }
          }
        }
      }
      rules.putAll(additionalRules);
      System.out.println("After END detection size: " + rules.size());

      // Add FROMs generated from BETWEENs
      additionalRules.clear();
      for (Sub key : rules.keySet()) {
        List<Rule> tr = new ArrayList<>();
        for (Rule r : rules.get(key)) {
          if (r.op == Operation.BETWEEN) {
            tr.add(r);
          }
        }

        // Rotational
        for (int i = 0; i < tr.size(); i++) {
          for (int j = i + 1; j < tr.size(); j++) {
            Rule r1 = tr.get(i);
            Rule r2 = tr.get(j);

            for (Rule fromRule : rules.values()) {
              if (fromRule.op != Operation.FROM) {
                continue;
              }

              if (fromRule.sub.equals(r1.t.sub1) && fromRule.t.sub1.equals(r2.t.sub1)) {
                addFrom(r2.t.sub2, fromRule.t.c, r1.t.sub2, additionalRules);
              }
            }
          }

          // Self distance
          Rule r1 = tr.get(i);
          for (Rule fromRule : rules.values()) {
            if (fromRule.op != Operation.FROM) {
              continue;
            }

            if (fromRule.sub.equals(r1.sub) && fromRule.t.sub1.equals(r1.t.sub1)) {
              addFrom(r1.t.sub2, fromRule.t.c, r1.sub, additionalRules);
            }
          }
        }
      }
      rules.putAll(additionalRules);
      System.out.println("After FROMs generated from BETWEENs size: " + rules.size());

      // FROM triangles
    /*  additionalRules.clear();
      List<Rule> tr = new ArrayList<>();
      for (Rule r : rules.values()) {
        if (r.op == Operation.FROM) {
          tr.add(r);
        }
      }
      for (int i = 0; i < tr.size(); i++) {
        Rule r1 = tr.get(i);
        for (Rule r2 : rules.get(r1.t.sub1)) {
          if (r2.op != Operation.FROM || r1.equals(r2)) {
            continue;
          }

          addFrom(r1.sub, new Coord(r1.t.c.x + r2.t.c.x, r1.t.c.y + r2.t.c.y), r2.t.sub1, additionalRules);
        }
      }
      rules.putAll(additionalRules);
      System.out.println("After FROMs triangles size: " + rules.size());*/

      
      // FROM with BETWEEN triangles
      additionalRules.clear();
      List<Rule> bets = new ArrayList<>();
      for (Rule r : rules.values()) {
        if (r.op == Operation.BETWEEN) {
          bets.add(r);
        }
      }

      for (int i = 0; i < bets.size(); i++) {
        Rule r1 = bets.get(i);
        Rule r2 = findFrom(r1.t.sub1, r1.t.sub2, rules);
        Rule r3 = findFrom(r1.t.sub1, r1.sub, rules);

        if (r2 != null) {
          for (int j = 0; j < bets.size(); j++) {
            Rule n1 = bets.get(j);
            if (n1.equals(r1)) {
              continue;
            }

            // End to end
            if (n1.t.sub1.equals(r1.t.sub1)) {
              Rule n2 = findFrom(n1.t.sub1, n1.t.sub2, rules);
              if (n2 != null) {
                Coord c = new Coord((n1.t.c.x + n2.t.c.x) / 2, (n1.t.c.y + n2.t.c.y) / 2);
                addFrom(r1.sub, c, r2.sub, additionalRules);
              }
            }
          }
        }

        if (r3 != null) {
          for (int j = 0; j < bets.size(); j++) {
            Rule n1 = bets.get(j);
            if (n1.equals(r1)) {
              continue;
            }

            // End to mid
            if (n1.sub.equals(r1.sub)) {
              Rule n2 = findFrom(n1.t.sub1, n1.t.sub2, rules);
              if (n2 != null) {
                Coord c = new Coord((n1.t.c.x + n2.t.c.x) * 2, (n1.t.c.y + n2.t.c.y) * 2);
                addFrom(r1.t.sub1, c, r2.t.sub2, additionalRules);
              }
            }
          }
        }
      }

      // Look for Ts
      for (int i = 0; i < bets.size(); i++) {
        Rule r1 = bets.get(i);
        for (int j = 0; j < bets.size(); j++) {
          if (i == j) continue;
          Rule r2 = bets.get(j);

          if (r1.t.sub2.equals(r2.sub)) {
            Rule n1 = findFrom(r1.t.sub1, r2.t.sub1, rules);
            //Rule n2 = findFrom(r1.t.sub, r2.t.sub1, rules);

           // if (n1) {
            //  addFrom()
            //}
          }
        }
      }

      rules.putAll(additionalRules);
      System.out.println("After FROMs with BETWEEN triangles size: " + rules.size());

    }

/*
    // Look for cycles
    for (Sub sub : nodes) {
      Set<Sub> cycleSet = detectCycle(sub, rules, new Coord(0, 0), Set.of(sub), true);
      if (!cycleSet.isEmpty())
        System.out.println(sub.s + " O " + cycleSet);
      for (Sub cs : cycleSet) {
        addIs(sub, cs, rules);
      }
    }
    System.out.println("After cycle detection size: " + rules.size());
*/
    Set<Sub> seen = new HashSet<>();
{

   Set<Sub> toSearch = new HashSet<>();
    toSearch.add(new Sub("X"));
    while (!toSearch.isEmpty()) {
      //System.out.println(formatList(toSearch, positions));
      Set<Sub> nextSet = new HashSet<>();
      for (Sub s : toSearch) {
        for (Rule r : rules.values()) {
          Set<Sub> ruleSet = new HashSet<>();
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


    Map<Sub, Coord> positions = new HashMap<>();
    for (int i = 0; i < 10; i++) {
      System.out.println("Positions: " + positions.size() + " of " + nodes.size());
      for (Sub sub : nodes) {
        if (positions.containsKey(sub)) continue;

        resolve(sub, rules, positions);
      }
    }
    System.out.println("After RESOLVE size: " + rules.size());


    // Look for implied BETWEEN matches.


    /*for (Rule rule : rules)
      System.out.println(rule);*/

    // BDVK is -112,+71 from X
   // rules.put("X", new Rule("X", Operation.FROM, new Target("BDVK", new Coord(112, -71))));
    //Coord c = resolve("X", rules, Set.of(), positions);
/*
    // Between matches
    for (Sub sub : nodes) {
      List<Rule> betweens = new ArrayList<>();
      for (Rule r : rules.get(sub)) {
        if (r.op == Operation.BETWEEN) {
          betweens.add(r);
        }
      }
      for (Rule r : betweens) {
        List<Rule> comps = new ArrayList<>();
        for (Rule r2 : rules.get(r.t.sub1)) {
          if (r2.op == Operation.BETWEEN && (r2.t.sub1.equals(sub) || r2.t.sub2.equals(sub))) {
            comps.add(r2);
          }
        }
        System.out.println(sub + " " + comps.size());
        //for (Rule r2 : comps) {
//
  //      }
      }
    }
*/


{
    seen.clear();
    Set<Sub> toSearch = new HashSet<>();
    toSearch.add(new Sub("X"));
    while (!toSearch.isEmpty()) {
      System.out.println(formatList(toSearch, positions));
      Set<Sub> nextSet = new HashSet<>();
      for (Sub s : toSearch) {
        for (Rule r : rules.values()) {
          Set<Sub> ruleSet = new HashSet<>();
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
for (Sub key : rules.keySet()) {
  for (Rule r : rules.get(key)) {
    if (r.op == Operation.IS) {
      System.out.println(r);
    }
  }
}


System.out.println("\nKnown values: " + positions.size());     
for (Sub key : positions.keySet()) {
  System.out.println(key.s + " is at " + positions.get(key));
  rules.removeAll(key);
}
System.out.println("\nRemaining rules: " + rules.size());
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

    Coord c = positions.get(new Sub("X"));
    System.out.println("answer is " + c);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
