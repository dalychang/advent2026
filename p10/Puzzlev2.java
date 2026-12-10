package dev.advent;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Puzzlev2 {
  
  enum Direction {
    UP("U"),
    DOWN("D"),
    LEFT("L"),
    RIGHT("R");

    private String letter;
    private Direction(String letter) {
      this.letter = letter;
    }

    String toLetter() {
      return letter;
    }
  }

  enum Type {
    CRYSTAL('#'),
    PATH('.'),
    ROBOT('@'),
    SHELTER('S');

    private char symbol;

    private Type(char symbol) {
      this.symbol = symbol;
    }
    
    public char getSymbol() {
      return symbol;
    }

    public static Type fromSymbol(char c) {
      for (Type type : Type.values()) {
        if (type.getSymbol() == c) {
          return type;
        }
      }
      throw new IllegalArgumentException("Bad symbol: " + c);
    }
  }

  record Point(int x, int y) {}
  record Route(Point start, Point end, int distance) {}

  record Grid(Type[][] grid, int maxX, int maxY) {
    @Override
    public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("Grid\n");
      for (int y = 0; y < maxY; y++) {
        sb.append("\t");
        for (int x = 0; x < maxX; x++) {
          sb.append(grid[x][y].getSymbol());
        }
        sb.append("\n");
      }
      sb.append("\n");
      return sb.toString();
    }

    public List<Point> getPositions(Type type) {
      List<Point> positions = new ArrayList<>();
      for (int x = 0; x < maxX; x++) {
        for (int y = 0; y < maxY; y++) {
          if (grid[x][y] == type) {
            positions.add(new Point(x, y));
          }
        }
      }
      return positions;
    }

    public boolean isReachable(Point p) {
      return grid[p.x][p.y] != Type.CRYSTAL;
    }

    public void findBestRoutes(Map<Point, Integer> distances, Point start) {
      Set<Point> seen = new HashSet<>();
      Queue<Point> toVisit = new LinkedList<>();
      toVisit.add(start);

      int currentDistance = 0;
      while (!toVisit.isEmpty()) {
        Queue<Point> nextBatch = new LinkedList<>();
        for (Point next : toVisit) {
          distances.put(next, currentDistance);

          Point left = new Point(next.x - 1, next.y);
          Point right = new Point(next.x + 1, next.y);
          Point up = new Point(next.x, next.y - 1);
          Point down = new Point(next.x, next.y + 1);

          if (!seen.contains(left) && isReachable(left)) {
            nextBatch.add(left);
            seen.add(left);
          }
          if (!seen.contains(right) && isReachable(right)) {
            nextBatch.add(right);
            seen.add(right);
          }
          if (!seen.contains(up) && isReachable(up)) {
            nextBatch.add(up);
            seen.add(up);
          }
          if (!seen.contains(down) && isReachable(down)) {
            nextBatch.add(down);
            seen.add(down);
          }
        }
        toVisit = nextBatch;
        currentDistance++;
      }
    }
  }

  record PathData(Point start, Point end, Map<Point, Integer> distances) {}

  static boolean isDoneIterating(List<Point> positions, List<PathData> pathData) {
    for (int i = 0; i < pathData.size(); i++) {
      if (!pathData.get(i).end.equals(positions.get(i))) {
        return false;
      }
    }
    return true;
  }

  static List<Point> updatePositions(Grid grid, List<PathData> pathData, List<Point> currPositions, Point delta) {
    List<Point> newPositions = new ArrayList<>();
    for (int i = 0; i < currPositions.size(); i++) {
      Point cp = currPositions.get(i);
      Point p = new Point(cp.x + delta.x, cp.y + delta.y);
      if (grid.isReachable(p)) {
        newPositions.add(p);
      } else {
        newPositions.add(cp);
      }
    }
    return List.copyOf(newPositions);
  }

  static Point directionToPoint(Direction d) {
    return switch (d) {
      case Direction.UP -> new Point(0, -1);
      case Direction.DOWN -> new Point(0, 1);
      case Direction.LEFT -> new Point(-1, 0);
      case Direction.RIGHT -> new Point(1, 0);
    };
  }

  record State(List<Point> positions, int cost, int priority) {}
  public static long score(Grid grid, Map<Point, Map<Point, Integer>> bestRoutesMap, List<Point> startPositions) {
    List<PathData> pathData = new ArrayList<>();
    for (Point start : startPositions) {
      for (Point shelter : bestRoutesMap.keySet()) {
        if (bestRoutesMap.get(shelter).containsKey(start)) {
          pathData.add(new PathData(start, shelter, bestRoutesMap.get(shelter)));
          break;
        }
      }
    }

    Set<List<Point>> visitedStates = new HashSet<>();
    PriorityQueue<State> queue = new PriorityQueue<>(
        Comparator.comparingInt(State::priority)
            .thenComparingInt(s -> -s.cost()));
    queue.add(new State(startPositions, 0, 0));

    while (!queue.isEmpty()) {
      State state = queue.poll();

      if (visitedStates.contains(state.positions)) continue;
      visitedStates.add(state.positions);

      if (isDoneIterating(state.positions, pathData)) {
        System.out.println("Cost = " + state.cost);
        return state.cost;
      }

      Map<Direction, List<Integer>> deltaMap = new HashMap<>();
      for (Direction d : Direction.values()) {
        List<Point> updatedPositions = updatePositions(grid, pathData, state.positions, directionToPoint(d));
        if (visitedStates.contains(updatedPositions)) continue; 

        int priority = 0;
        for (int i = 0; i < pathData.size(); i++) {
          priority = Math.max(pathData.get(i).distances.get(updatedPositions.get(i)), priority);
        }
        
        queue.add(new State(updatedPositions, state.cost + 1, priority + state.cost));
      }
    }

    throw new RuntimeException();
  }

  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p10/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    List<List<String>> regionList = new ArrayList<>();
    List<String> regionLines = new ArrayList<>();
    for (String line : lines) {
      if (line.isEmpty() && !regionLines.isEmpty())  {
        regionList.add(regionLines);
        regionLines = new ArrayList<>();
        continue;
      }
      regionLines.add(line);
    }
    if (!regionLines.isEmpty())  {
      regionList.add(regionLines);
    }
    System.out.println("RL " + regionList.size());

    long total = 1;
    for (List<String> linesForRegion : regionList) {
      System.out.println("\n\n");

      char[][] charGrid = Helper.readCharGrid(linesForRegion);

      Type[][] typeGridArray = new Type[charGrid.length][charGrid[0].length];
      for (int y = 0; y < typeGridArray[0].length; y++) {
        for (int x = 0; x < typeGridArray.length; x++) {
          typeGridArray[x][y] = Type.fromSymbol(charGrid[x][y]);
        }
      }

      Grid grid = new Grid(typeGridArray, typeGridArray.length, typeGridArray[0].length);
      System.out.println(grid);

      List<Point> robotPositions = grid.getPositions(Type.ROBOT);
      List<Point> shelterPositions = grid.getPositions(Type.SHELTER);

      Map<Point, List<Point>> reachableShelters = new HashMap<>();
      Map<Point, Map<Point, Integer>> bestRoutesMap = new HashMap<>();
      for (Point end : shelterPositions) {
        Map<Point, Integer> routes = new HashMap<>();
        grid.findBestRoutes(routes, end);
        bestRoutesMap.put(end, routes);
      }

      long regionTotal = score(grid, bestRoutesMap, robotPositions);

      total *= regionTotal;
    }

    System.out.println("Answer is " + total);
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
