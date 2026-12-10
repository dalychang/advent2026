package dev.advent;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public class DisjointSet<E> {
  private Set<Set<E>> groups = new HashSet<>();

  public DisjointSet() {
  }

  public DisjointSet(DisjointSet<E> dSet) {
    this();

    for (Set<E> set : dSet.groups) {
      groups.add(new HashSet<>(set));
    }
  }

  public void add(E e) {
    if (!contains(e)) {
      Set<E> set = new HashSet<>();
      set.add(e);
      groups.add(set);
    }
  }

  public boolean contains(E e) {
    for (Set<E> group : groups) {
      if (group.contains(e)) {
        return true;
      }
    }
    return false;
  }

  private Set<E> get(E e) {
    for (Set<E> group : groups) {
      if (group.contains(e)) {
        return group;
      }
    }
    return null;
  }

  public boolean isConnected(E a, E b) {
    Set<E> groupA = get(a);
    Set<E> groupB = get(b);

    if (groupA != null && groupB != null) {
      if (groupA.equals(groupB)) {
        return true;
      }
    }
    return false;
  }

  public boolean join(E a, E b) {
    Set<E> groupA = get(a);
    Set<E> groupB = get(b);

    if (groupA != null && groupB != null) {
      if (groupA.equals(groupB)) {
        return true;
      }
      groups.remove(groupB);
      groups.remove(groupA);
      groupA.addAll(groupB);
      groups.add(groupA);
    } else if (groupA == null && groupB == null) {
      return false;
    } else if (groupB == null) {
      groups.remove(groupA);
      groupA.add(b);
      groups.add(groupA);
    } else {
      groups.remove(groupB);
      groupB.add(a);
      groups.add(groupB);
    }
    return true;
  }

  public int size() {
    return groups.size();
  }
}