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

  public static char findCharacter(String seed, long index, Map<Long, StringFragment> fragmentMap, List<StringFragment> fragmentList, List<Long> fragmentStarts) {
    if (index < seed.length()) {
      return seed.charAt((int)index);
    }
    // First find the fragment that contains this character.
    // TODO: binary search.
    StringFragment fragment = null;
    for (int i = fragmentList.size() - 1; i >= 0; i--) {
      if (fragmentList.get(i).fragmentStart <= index) {
        fragment = fragmentList.get(i);
        break;
      }
    }

    // Find next index.
    long nextIndex = fragment.fragmentEnd - index + fragment.offsetStart - 1;
    //System.out.println("Next index: " + nextIndex);
    return findCharacter(seed, nextIndex, fragmentMap, fragmentList, fragmentStarts);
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

    Map<Long, StringFragment> fragmentMap = new HashMap<>();
    List<StringFragment> fragmentList = new ArrayList<>();
    List<Long> fragmentStarts = new ArrayList<>();
    
    int count = 0;
    long length = seed.length();
    while (length < (passwordStart + passwordLength)) {
      count++;
      fragmentStarts.add(length);
      StringFragment fragment = new StringFragment(length, length + count, count - 1, count);
      fragmentMap.put(length, fragment);
      fragmentList.add(fragment);
      length += count;
    }
    System.out.println("\nLength is " + length);
    //System.out.println("\n\n" + fragmentList);

    StringBuilder sb = new StringBuilder();
    for (long index = passwordStart - 1; index < passwordStart + passwordLength - 1; index++) {
      char c = findCharacter(seed, index, fragmentMap, fragmentList, fragmentStarts);
      sb.append(c);
      //System.out.println("\t\t" + c);
    }
    System.out.println("\n" + sb.toString());
    //System.out.println("answer is " + s.substring(passwordStart - 1, passwordStart + passwordLength - 1));
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}