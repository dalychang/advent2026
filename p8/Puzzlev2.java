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
  
  static Pattern SEED_PATTERN = Pattern.compile("Seed: (\\w+)\\s*");
  static Pattern PW_START_PATTERN = Pattern.compile("Password start: (\\d+)\\s*");
  static Pattern PW_LENGTH_PATTERN = Pattern.compile("Password length: (\\d+)\\s*");
  
  record StringFragment(long fragmentStart, long fragmentEnd, long offsetStart, long offsetEnd) {}

  public static String matchIt(String s, Pattern p) {
    Matcher m = p.matcher(s);
    if (!m.find()) return null;
    return m.group(1);
  }

  public static StringFragment findFragment(long index, List<StringFragment> fragmentList) {
    int min = 0;
    int max = fragmentList.size() - 1;
    int i = 100;
    while (max - min > 1) {
      i--;
      if (i < 0) throw new RuntimeException();
      int half = min + (max - min) / 2;
      StringFragment sf = fragmentList.get(half);
      if (sf.fragmentStart <= index && sf.fragmentEnd > index) {
        return sf;
      }

      if (sf.fragmentStart > index) {
        max = half;
      } else {
        min = half;
      }
    }
    StringFragment sf = fragmentList.get(min);
    if (sf.fragmentStart <= index && sf.fragmentEnd > index) {
      return sf;
    }
    sf = fragmentList.get(max);
    if (sf.fragmentStart <= index && sf.fragmentEnd > index) {
      return sf;
    }
    return null;
  }

  public static char findCharacter(String seed, long index, List<StringFragment> fragmentList) {
    if (index < seed.length()) {
      return seed.charAt((int)index);
    }
    // First find the fragment that contains this character.
    StringFragment fragment = findFragment(index, fragmentList);
    
    // Find next index.
    long nextIndex = fragment.fragmentEnd - index + fragment.offsetStart - 1;
    return findCharacter(seed, nextIndex, fragmentList);
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p8/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    String seed = matchIt(lines.get(0), SEED_PATTERN);
    long passwordStart = Long.parseLong(matchIt(lines.get(1), PW_START_PATTERN));
    long passwordLength = Long.parseLong(matchIt(lines.get(2), PW_LENGTH_PATTERN));

    System.out.println("Seed: " + seed);
    System.out.println("Start: " + passwordStart);
    System.out.println("Length: " + passwordLength);

    passwordStart += 100000000000000L;

    List<StringFragment> fragmentList = new ArrayList<>();
    
    int count = 0;
    long length = seed.length();
    while (length < (passwordStart + passwordLength)) {
      count++;
      StringFragment fragment = new StringFragment(length, length + count, count - 1, count);
      fragmentList.add(fragment);
      length += count;
    }
    System.out.println("\nLength is " + length);

    long intermediateTime = clock.millis();
    System.out.println("time taken to generate: " + (intermediateTime - startTime) + "ms");

    StringBuilder sb = new StringBuilder();
    for (long index = passwordStart - 1; index < passwordStart + passwordLength - 1; index++) {
      char c = findCharacter(seed, index, fragmentList);
      sb.append(c);
    }

    System.out.println("\n************************");
    System.out.println("   " + sb.toString());
    System.out.println("************************\n");
    
    System.out.println("time taken to search: " + (clock.millis() - intermediateTime) + "ms");
  }
}