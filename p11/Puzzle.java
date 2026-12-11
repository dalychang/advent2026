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
  static Pattern ADD_PATTERN = Pattern.compile("acc = acc \\+ (\\-?\\d+)(?: if acc ([><]) (\\-?\\d+))?");
  static Pattern SUB_PATTERN = Pattern.compile("acc = (\\-?\\d+) \\- acc(?: if acc ([><]) (\\-?\\d+))?");

  enum Comparison {
    GREATER_THAN(">"),
    LESS_THAN("<");

    private String symbol;
    private Comparison(String symbol) {
      this.symbol = symbol;
    }

    public String getSymbol() { return symbol; }
    public static Comparison fromSymbol(String symbol) {
      for (Comparison c : Comparison.values()) {
        if (c.getSymbol().equals(symbol)) {
          return c;
        }
      }
      throw new RuntimeException(symbol);
    }
  }
  
  enum Operator {
    ADD,
    SUB
  }

  record Condition(Comparison comparison, long value) {}
  record Instruction(Operator op, long value, Condition condition) {}

  public static long calculate(List<Instruction> instructions, long input) {
    long acc = input;
    for (Instruction i : instructions) {
      if (i.condition != null) {
        if (i.condition.comparison == Comparison.GREATER_THAN) {
          if (!(acc > i.condition.value)) {
            continue;
          }
        } else if (i.condition.comparison == Comparison.LESS_THAN) {
          if (!(acc < i.condition.value)) {
            continue;
          }
        }
      }

      acc = switch (i.op) {
        case Operator.ADD -> acc + i.value;
        case Operator.SUB -> i.value - acc;
      };
    }
    return acc;
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p11/example.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    long answer = 0;
    List<Instruction> instructions = new ArrayList<>();
    for (String line : lines) {
      Operator op = null;
      long value = 0;
      Condition c = null;

      Matcher m = ADD_PATTERN.matcher(line);
      if (m.find()) {
        if (m.group(2) != null) {
          c = new Condition(Comparison.fromSymbol(m.group(2)), Long.parseLong(m.group(3)));
        }
        value = Long.parseLong(m.group(1));

        instructions.add(new Instruction(Operator.ADD, value, c));
        continue;
      }
      
      m = SUB_PATTERN.matcher(line);
      if (m.find()) {
        if (m.group(2) != null) {
          c = new Condition(Comparison.fromSymbol(m.group(2)), Long.parseLong(m.group(3)));
        }
        value = Long.parseLong(m.group(1));

        instructions.add(new Instruction(Operator.SUB, value, c));

        continue;
      }

      throw new RuntimeException("Unmatched line: " + line);
    }

    //System.out.println(instructions);

    answer = calculate(instructions, 2026L);

    System.out.println("answer is " + answer);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
