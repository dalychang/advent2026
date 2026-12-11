package dev.advent;

import com.google.common.collect.DiscreteDomain;
import com.google.common.collect.RangeSet;
import com.google.common.collect.TreeRangeSet;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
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
  record Range(long min, long max) {
    public boolean isValid() {
      return min <= max;
    }
  }
  record Constraint() {}

  public static long calculate(Instruction i, long input) {
    long acc = input;

    if (i.condition != null) {
      if (i.condition.comparison == Comparison.GREATER_THAN) {
        if (!(acc > i.condition.value)) {
          return acc;
        }
      } else if (i.condition.comparison == Comparison.LESS_THAN) {
        if (!(acc < i.condition.value)) {
          return acc;
        }
      }
    }

    acc = switch (i.op) {
      case Operator.ADD -> acc + i.value;
      case Operator.SUB -> i.value - acc;
    };

    return acc;
  }

  public static Range runReverseOp(Instruction instruction, Range range) {
    long min = switch (instruction.op) {
      case Operator.ADD -> range.min - instruction.value;
      case Operator.SUB -> -range.min + instruction.value;
    };
    long max = switch (instruction.op) {
      case Operator.ADD -> range.max - instruction.value;
      case Operator.SUB -> -range.max + instruction.value;
    };

    // The subtraction can flip these values.
    return new Range(Math.min(min, max), Math.max(min, max));
  }

  public static List<Range> merge(List<Range> ranges) {
    RangeSet<Long> rangeSet = TreeRangeSet.create();
    for (Range r : ranges) {
      rangeSet.add(com.google.common.collect.Range.<Long>closed(r.min, r.max).canonical(DiscreteDomain.longs()));
    }

    List<Range> newRanges = new ArrayList<>();
    for (com.google.common.collect.Range<Long> gRange : rangeSet.asRanges()) {
      newRanges.add(new Range(gRange.lowerEndpoint(), gRange.upperEndpoint() - 1L));
    }

    return newRanges;
  }

  public static List<Range> computeRanges(Instruction instruction, Range range) {
    List<Range> ranges = new ArrayList<>();
    if (instruction.condition == null) {
      ranges.add(runReverseOp(instruction, range));
    } else {
      Range rd = runReverseOp(instruction, range);
      if (instruction.condition.comparison == Comparison.GREATER_THAN) {
        ranges.add(new Range(Math.max(instruction.condition.value + 1, rd.min), rd.max));
        ranges.add(new Range(Math.max(rd.min, range.min), Math.min(Math.min(rd.max, instruction.condition.value + 1), range.max)));
        ranges.add(new Range(range.min, Math.min(instruction.condition.value, range.max)));
      } else if (instruction.condition.comparison == Comparison.LESS_THAN) {
        ranges.add(new Range(rd.min, Math.min(rd.max, instruction.condition.value - 1)));
        ranges.add(new Range(Math.max(Math.max(rd.min, instruction.condition.value - 1), range.min), Math.min(rd.max, range.max)));
        ranges.add(new Range(Math.max(instruction.condition.value, range.min), range.max)); 
      }
    }

    List<Range> updatedRanges = new ArrayList<>();
    for (Range r : ranges) {
      if (r.isValid()) {
        updatedRanges.add(r);
      }
    }
      
    return updatedRanges;
  }

  public static List<Range> computeRanges(List<Instruction> instructions, long output) {
    List<Range> ranges = new ArrayList<>();
    ranges.add(new Range(output, output));

    for (int i = instructions.size() - 1; i >= 0; i--) {
      //System.out.println("Instruction " + (instructions.size() - i) + " of " + instructions.size());
      List<Range> updatedRanges = new ArrayList<>();
      for (Range range : ranges) {
        updatedRanges.addAll(computeRanges(instructions.get(i), range));
      }

      ranges = merge(updatedRanges);
    }

    return ranges;
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p11/input.txt");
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

    List<Range> ranges = computeRanges(instructions, 2026L);
    for (Range r : ranges) {
      answer += (r.max - r.min + 1);
    }
    System.out.println("\n");

    System.out.println("answer is " + answer);
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
