package dev.advent;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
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
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Puzzlev3 {
  
  public static long calculate(String s) {
    return 1;
  }

  enum Direction {
    UP,
    DOWN,
    LEFT,
    RIGHT
  }

  enum Connector {
    UP_LEFT,
    UP_RIGHT,
    DOWN_LEFT,
    DOWN_RIGHT,
    OBSTRUCTION,
    LEFT_RIGHT,
    UP_DOWN,
    UNKNOWN
  }

  record Point(int x, int y) {}

  record Tile(Connector connector) {
    static Tile create(char letter) {
      return switch (letter + "") {
        case "F" -> new Tile(Connector.DOWN_RIGHT);
        case "L" -> new Tile(Connector.UP_RIGHT);
        case "J" -> new Tile(Connector.UP_LEFT);
        case "7" -> new Tile(Connector.DOWN_LEFT);
        case "-" -> new Tile(Connector.LEFT_RIGHT);
        case "|" -> new Tile(Connector.UP_DOWN);
        case "#" -> new Tile(Connector.OBSTRUCTION);
        case "." -> new Tile(Connector.UNKNOWN);
        default -> throw new IllegalArgumentException(letter + "");
      };
    }

    @Override
    public String toString() {
      return switch (connector) {
        case Connector.DOWN_RIGHT -> "F";
        case Connector.UP_RIGHT -> "L";
        case Connector.UP_LEFT -> "J";
        case Connector.DOWN_LEFT -> "7";
        case Connector.LEFT_RIGHT -> "-";
        case Connector.UP_DOWN -> "|";
        case Connector.OBSTRUCTION -> "#";
        case Connector.UNKNOWN -> ".";
        default -> throw new IllegalArgumentException(connector.toString());
      };
    }

    long getCost(int x, int y) {
      long baseCost = switch (connector) {
        case Connector.UP_DOWN -> 2;
        case Connector.LEFT_RIGHT -> 3;
        case Connector.DOWN_RIGHT -> 5;
        case Connector.DOWN_LEFT -> 7;
        case Connector.UP_RIGHT -> 11;
        case Connector.UP_LEFT -> 13;
        case Connector.OBSTRUCTION -> 0;
        case Connector.UNKNOWN -> 0;
      };
      
      return baseCost * (x * 1000 + y + 1);
    }

    boolean isBlocked(Direction direction) {
      switch (direction) {
        case RIGHT:
          return Connector.UP_DOWN == connector
              || Connector.UP_LEFT == connector
              || Connector.DOWN_LEFT == connector
              || Connector.OBSTRUCTION == connector;
        case LEFT:
          return Connector.UP_DOWN == connector
              || Connector.UP_RIGHT == connector
              || Connector.DOWN_RIGHT == connector
              || Connector.OBSTRUCTION == connector;
        case UP:
          return Connector.LEFT_RIGHT == connector
              || Connector.DOWN_LEFT == connector
              || Connector.DOWN_RIGHT == connector
              || Connector.OBSTRUCTION == connector;
        case DOWN:
          return Connector.LEFT_RIGHT == connector
              || Connector.UP_LEFT == connector
              || Connector.UP_RIGHT == connector
              || Connector.OBSTRUCTION == connector;
        default:
          return false;
      }
    }

    boolean isConnector(Direction direction) {
      switch (direction) {
        case LEFT:
          return Connector.LEFT_RIGHT == connector
              || Connector.UP_LEFT == connector
              || Connector.DOWN_LEFT == connector;
        case RIGHT:
          return Connector.LEFT_RIGHT == connector
              || Connector.UP_RIGHT == connector
              || Connector.DOWN_RIGHT == connector;
        case DOWN:
          return Connector.UP_DOWN == connector
              || Connector.DOWN_LEFT == connector
              || Connector.DOWN_RIGHT == connector;
        case UP:
          return Connector.UP_DOWN == connector
              || Connector.UP_LEFT == connector
              || Connector.UP_RIGHT == connector;
        default:
          return false;
      }
    }
  }

  record TileGrid(Tile[][] grid, int maxX, int maxY) {
    @Override
    public String toString() {
      return toString(Map.of());
    }

    public String toString(Map<Point, Tile> overlay) {
      StringBuilder sb = new StringBuilder();
      sb.append("TileGrid\n");
      for (int y = 0; y < maxY; y++) {
        sb.append("\t");
        for (int x = 0; x < maxX; x++) {
          Point p = new Point(x, y);
          Tile tile = overlay.getOrDefault(p, grid[x][y]);
          sb.append(tile);
        }
        sb.append("\n");
      }
      sb.append("\n");
      return sb.toString();
    }

    public long getCost() {
      long cost = 0;
      for (int x = 0; x < maxX; x++) {
        for (int y = 0; y < maxY; y++) {
          cost += grid[x][y].getCost(x, y);
        }
      }
      return cost;
    }

    private Tile resolve(int x, int y) {
      // Which directions are blocked?
      boolean up = (y - 1 < 0 || grid[x][y - 1].isBlocked(Direction.DOWN));
      boolean down = (y + 1 >= maxY || grid[x][y + 1].isBlocked(Direction.UP));
      boolean left = (x - 1 < 0 || grid[x - 1][y].isBlocked(Direction.RIGHT));
      boolean right = (x + 1 >= maxX || grid[x + 1][y].isBlocked(Direction.LEFT));
      int blockCount = (up ? 1 : 0) + (down ? 1 : 0) + (left ? 1 : 0) + (right ? 1 : 0);

      if (blockCount == 2) {
        if (up && down) {
          return new Tile(Connector.LEFT_RIGHT);
        } else if (left && right) {
          return new Tile(Connector.UP_DOWN);
        } else if (left && up) {
          return new Tile(Connector.DOWN_RIGHT);
        } else if (left && down) {
          return new Tile(Connector.UP_RIGHT);
        } else if (right && up) {
          return new Tile(Connector.DOWN_LEFT);
        } else if (right && down) {
          return new Tile(Connector.UP_LEFT);
        }
      }

      boolean cUp = (!up && grid[x][y - 1].isConnector(Direction.DOWN));
      boolean cDown = (!down && grid[x][y + 1].isConnector(Direction.UP));
      boolean cLeft = (!left && grid[x - 1][y].isConnector(Direction.RIGHT));
      boolean cRight = (!right && grid[x + 1][y].isConnector(Direction.LEFT));
      int connectorCount = (cUp ? 1 : 0) + (cDown ? 1 : 0) + (cLeft ? 1 : 0) + (cRight ? 1 : 0);

      if (connectorCount != 2) return grid[x][y];

      if (cUp && cDown) {
        return new Tile(Connector.UP_DOWN);
      } else if (cLeft && cRight) {
        return new Tile(Connector.LEFT_RIGHT);
      } else if (cLeft && cUp) {
        return new Tile(Connector.UP_LEFT);
      } else if (cLeft && cDown) {
        return new Tile(Connector.DOWN_LEFT);
      } else if (cRight && cUp) {
        return new Tile(Connector.UP_RIGHT);
      } else if (cRight && cDown) {
        return new Tile(Connector.DOWN_RIGHT);
      }

      throw new RuntimeException ("Unexpected " + grid[x][y]);
    }

    public long iterate() {
      long tilesResolved = 0;
      for (int x = 0; x < maxX; x++) {
        for (int y = 0; y < maxY; y++) {
          if (grid[x][y].connector == Connector.UNKNOWN) {
            Tile resolvedTile = resolve(x, y);
            if (resolvedTile.connector != Connector.UNKNOWN) {
              grid[x][y] = resolvedTile;
              tilesResolved++;
            }
          }
        }
      }
      return tilesResolved;
    }

    Point findUnknown() {
      for (int x = 0; x < maxX; x++) {
        for (int y = 0; y < maxY; y++) {
          if (grid[x][y].connector == Connector.UNKNOWN) {
            return new Point(x, y);
          }
        }
      }
      return null;
    }

    boolean checkForUnknown(Point p) {
      if (p.x < 0 || p.x >= maxX || p.y < 0 || p.y >= maxY) return false;
      return grid[p.x][p.y].connector == Connector.UNKNOWN; 
    }

    void testPoint(Point p, Set<Point> exploredPoints, Set<Point> blobPoints, Queue<Point> toExplorePoints) {
      if (exploredPoints.contains(p)) return;
      if (checkForUnknown(p)) {
        blobPoints.add(p);
        toExplorePoints.add(p);
        exploredPoints.add(p);
      }
    }

    Set<Point> findBlob() {
      Point startingPoint = findUnknown();
      if (startingPoint == null) {
        return Set.of();
      }

      Set<Point> exploredPoints = new HashSet<>();
      Set<Point> blobPoints = new HashSet<>();
      blobPoints.add(startingPoint);

      Queue<Point> toExplorePoints = new LinkedList<>(blobPoints);
      while (!toExplorePoints.isEmpty()) {
        Point p = toExplorePoints.remove();

        testPoint(new Point(p.x - 1, p.y), exploredPoints, blobPoints, toExplorePoints);
        testPoint(new Point(p.x + 1, p.y), exploredPoints, blobPoints, toExplorePoints);
        testPoint(new Point(p.x, p.y - 1), exploredPoints, blobPoints, toExplorePoints);
        testPoint(new Point(p.x, p.y + 1), exploredPoints, blobPoints, toExplorePoints);
      }
      return blobPoints;
    }

    boolean isBlocked(Point p, Direction direction, Map<Point, Tile> overlay) {
      if (p.x < 0 || p.x >= maxX || p.y < 0 || p.y >= maxY) return true;
      Tile tile = overlay.getOrDefault(p, grid[p.x][p.y]);
      return tile.isBlocked(direction);
    }

    boolean isConnector(Point p, Direction direction, Map<Point, Tile> overlay) {
      if (p.x < 0 || p.x >= maxX || p.y < 0 || p.y >= maxY) return false;
      Tile tile = overlay.getOrDefault(p, grid[p.x][p.y]);
      return tile.isConnector(direction);
    }
/*
    boolean checkValidityPoints(Map<Point, Tile> overlay) {
      for (Point p : overlay.keySet()) {
        Tile t = overlay.get(p);
        boolean valid = false;
        switch (t.connector) {
          case Connector.UP_DOWN:
            valid = isBlocked(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                && isBlocked(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                && isConnector(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                && isConnector(new Point(p.x, p.y + 1), Direction.UP, overlay);
            break;    
          case Connector.UP_LEFT:
            valid = isConnector(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                && isBlocked(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                && isConnector(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                && isBlocked(new Point(p.x, p.y + 1), Direction.UP, overlay);
            break;    
          case Connector.UP_RIGHT:
            valid = isBlocked(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                && isConnector(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                && isConnector(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                && isBlocked(new Point(p.x, p.y + 1), Direction.UP, overlay);
            break;    
          case Connector.LEFT_RIGHT:
            valid = isConnector(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                && isConnector(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                && isBlocked(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                && isBlocked(new Point(p.x, p.y + 1), Direction.UP, overlay);
            break;    
          case Connector.DOWN_LEFT:
            valid = isConnector(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                && isBlocked(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                && isBlocked(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                && isConnector(new Point(p.x, p.y + 1), Direction.UP, overlay);
            break;    
          case Connector.DOWN_RIGHT:
            valid = isBlocked(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                && isConnector(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                && isBlocked(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                && isConnector(new Point(p.x, p.y + 1), Direction.UP, overlay);
            break;    
          default:
            System.out.println("Bad connector: " + t.connector);
        }

        if (!valid) return false;
      }

      return true;
    }
*/
    boolean checkValidity(Map<Point, Tile> overlay) {
     // if (!checkValidityPoints(overlay)) return false;

      for (int x = 0; x < maxX; x++) {
        for (int y = 0; y < maxY; y++) {
          Point p = new Point(x, y);
          Tile t = overlay.getOrDefault(p, grid[x][y]);

          boolean valid = switch (t.connector) {
            case Connector.UP_DOWN ->
              isBlocked(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                  && isBlocked(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                  && isConnector(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                  && isConnector(new Point(p.x, p.y + 1), Direction.UP, overlay);
            case Connector.UP_LEFT ->
              isConnector(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                  && isBlocked(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                  && isConnector(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                  && isBlocked(new Point(p.x, p.y + 1), Direction.UP, overlay);
            case Connector.UP_RIGHT ->
              isBlocked(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                  && isConnector(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                  && isConnector(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                  && isBlocked(new Point(p.x, p.y + 1), Direction.UP, overlay);
            case Connector.LEFT_RIGHT ->
              isConnector(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                  && isConnector(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                  && isBlocked(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                  && isBlocked(new Point(p.x, p.y + 1), Direction.UP, overlay);
            case Connector.DOWN_LEFT ->
              isConnector(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                  && isBlocked(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                  && isBlocked(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                  && isConnector(new Point(p.x, p.y + 1), Direction.UP, overlay);
            case Connector.DOWN_RIGHT ->
              isBlocked(new Point(p.x - 1, p.y), Direction.RIGHT, overlay)
                  && isConnector(new Point(p.x + 1, p.y), Direction.LEFT, overlay)
                  && isBlocked(new Point(p.x, p.y - 1), Direction.DOWN, overlay)
                  && isConnector(new Point(p.x, p.y + 1), Direction.UP, overlay);
            case Connector.OBSTRUCTION -> true;      
            default -> false;
          };

          if (!valid) {
            return false;
          }
        }
      }

      return true;
    }

    Set<Tile> findPossibleTiles(Point p, Map<Point, Tile> overlay) {
      boolean bUp = isBlocked(new Point(p.x, p.y - 1), Direction.DOWN, overlay);
      boolean bDown = isBlocked(new Point(p.x, p.y + 1), Direction.UP, overlay);
      boolean bLeft = isBlocked(new Point(p.x - 1, p.y), Direction.RIGHT, overlay);
      boolean bRight = isBlocked(new Point(p.x + 1, p.y), Direction.LEFT, overlay);
      boolean cUp = isConnector(new Point(p.x, p.y - 1), Direction.DOWN, overlay);
      boolean cDown = isConnector(new Point(p.x, p.y + 1), Direction.UP, overlay);
      boolean cLeft = isConnector(new Point(p.x - 1, p.y), Direction.RIGHT, overlay);
      boolean cRight = isConnector(new Point(p.x + 1, p.y), Direction.LEFT, overlay);

      Set<Tile> tiles = new HashSet<>();
      if ((cUp || !bUp) && !bLeft) tiles.add(new Tile(Connector.UP_LEFT));
      if ((cUp || !bUp) && !bRight) tiles.add(new Tile(Connector.UP_RIGHT));
      if ((cUp || !bUp) && !bDown) tiles.add(new Tile(Connector.UP_DOWN));
      if ((cDown || !bDown) && !bLeft) tiles.add(new Tile(Connector.DOWN_LEFT));
      if ((cDown || !bDown) && !bRight) tiles.add(new Tile(Connector.DOWN_RIGHT));
      if ((cDown || !bDown) && !bUp) tiles.add(new Tile(Connector.UP_DOWN));
      if ((cLeft || !bLeft) && !bDown) tiles.add(new Tile(Connector.DOWN_LEFT));
      if ((cLeft || !bLeft) && !bRight) tiles.add(new Tile(Connector.LEFT_RIGHT));
      if ((cLeft || !bLeft) && !bUp) tiles.add(new Tile(Connector.UP_LEFT));
      if ((cRight || !bRight) && !bDown) tiles.add(new Tile(Connector.DOWN_RIGHT));
      if ((cRight || !bRight) && !bLeft) tiles.add(new Tile(Connector.LEFT_RIGHT));
      if ((cRight || !bRight) && !bUp) tiles.add(new Tile(Connector.UP_RIGHT));
      return tiles;
    }

    void applyOverlay(Map<Point, Tile> overlay) {
      for (Point p : overlay.keySet()) {
        grid[p.x][p.y] = overlay.get(p);
      }
    }
  }

  static long perm = 0;
  static long permTotal = 1;
  static boolean permLocked = false;

  public static DisjointSet<Point> buildDisjointSet(TileGrid tileGrid, Map<Point, Tile> overlay) {
    DisjointSet<Point> dSet = new DisjointSet<>();
    for (int y = 0; y < tileGrid.maxY; y++) {
      for (int x = 0; x < tileGrid.maxX; x++) {
        Point p = new Point(x, y);
        Tile tile = overlay.getOrDefault(p, tileGrid.grid[x][y]);
        if (tile.connector == Connector.UNKNOWN || tile.connector == Connector.OBSTRUCTION) {
          continue;
        }
        
        dSet.add(p);

        Point pLeft = new Point(x - 1, y);
        Point pUp = new Point(x, y - 1);
        int prejoin = dSet.size();
        if (tileGrid.isConnector(p, Direction.LEFT, overlay) && tileGrid.isConnector(pLeft, Direction.RIGHT, overlay)) {
          dSet.join(p, pLeft);
        }
        if (tileGrid.isConnector(p, Direction.UP, overlay) && tileGrid.isConnector(new Point(x, y - 1), Direction.DOWN, overlay)) {
          dSet.join(p, pUp);
        }
      }
    }
    return dSet;
  }

  record CheckPair(Map<Point, Tile> overlay, DisjointSet<Point> dSet) {}
  public static CheckPair check(TileGrid tileGrid, Map<Point, Tile> pendingOverlay, Set<Point> pointsLeft, DisjointSet<Point> dSet, int iter) {
    if (pointsLeft.isEmpty()) {
      // Do the check.
      perm++;
      permLocked = true;
      if (perm % 1000000 == 0)
      System.out.println("\t" + perm + "/" + permTotal + " permutations.");
      if (tileGrid.checkValidity(pendingOverlay)) {
        DisjointSet<Point> newDisjointSet = buildDisjointSet(tileGrid, pendingOverlay);
        System.out.println("\t\tDSet Before=" + dSet.size() + " After=" + newDisjointSet.size());

        System.out.println(tileGrid + "\n");
        System.out.println(tileGrid.toString(pendingOverlay));
        if (newDisjointSet.size() < dSet.size()) {
          return new CheckPair(pendingOverlay, newDisjointSet);
        } else {
          return null;
        }
      } else {
        
        return null;
      }
    }

    Set<Point> newPointsLeft = new HashSet<>(pointsLeft);

    Multimap<Point, Tile> pointPossibilties = HashMultimap.create();
    for (Point point : pointsLeft) {
      Set<Tile> possibleTiles = tileGrid.findPossibleTiles(point, pendingOverlay);
      // If any point returns no possibilties, then this config doesn't work.
      if (possibleTiles.isEmpty()) return null;

      pointPossibilties.putAll(point, possibleTiles);
    }

    List<Point> sortedPoint = new ArrayList<>(pointsLeft);
    sortedPoint.sort(Comparator.comparingInt(v -> pointPossibilties.get(v).size()));

    Point currentPoint = sortedPoint.get(0);
    newPointsLeft.remove(currentPoint);

    if (!permLocked)
      permTotal *= pointPossibilties.get(currentPoint).size();
    for (Tile tile : pointPossibilties.get(currentPoint)) {
      pendingOverlay.put(currentPoint, tile);
      CheckPair checkPair = check(tileGrid, pendingOverlay, newPointsLeft, dSet, iter + 1);
      if (checkPair != null) {
        return checkPair;
      }
      pendingOverlay.remove(currentPoint);
    }

    return null;
  }

  record IterateResult(int blobSize, DisjointSet<Point> dSet) {}
  public static IterateResult iterate(TileGrid tileGrid, DisjointSet<Point> dSet) {
    Set<Point> blob = tileGrid.findBlob();
    if (blob.isEmpty()) return new IterateResult(0, dSet);

    System.out.println("Working on a blob of size " + blob.size());
    
    Map<Point, Tile> pendingOverlay = new HashMap<>();
    CheckPair checkPair = check(tileGrid, pendingOverlay, blob, dSet, 1);
    if (checkPair == null) {
      System.out.println("Failed to complete blob");
      throw new RuntimeException();
    } else {
      System.out.println("Completed blob");
      tileGrid.applyOverlay(checkPair.overlay);
    }
    return new IterateResult(blob.size(), checkPair.dSet);
  }
 
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p9/attempt/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();
    
    char[][] grid = Helper.readCharGrid(lines);
    Helper.printCharMap(grid);

    Tile[][] tileGridArray = new Tile[grid.length][grid[0].length];
    for (int y = 0; y < tileGridArray[0].length; y++) {
      for (int x = 0; x < tileGridArray.length; x++) {
        tileGridArray[x][y] = Tile.create(grid[x][y]);
      }
    }

    TileGrid tileGrid = new TileGrid(tileGridArray, tileGridArray.length, tileGridArray[0].length);
    long resolvedTiles = 0;
    do {
      resolvedTiles = tileGrid.iterate();
      System.out.println("Resolved " + resolvedTiles + " tiles.");
    } while (resolvedTiles > 0);

    DisjointSet<Point> dSet = buildDisjointSet(tileGrid, Map.of());
    System.out.println("Build DisjointSet with " + dSet.size() + " groups.");

    /*long answer = 0;
    for (String line : lines) {
      System.out.println(line);
      answer += calculate(line);
    }
    */
    System.out.println(tileGrid);

    System.out.println("Starting next phase");
    
    int blobSize = Integer.MAX_VALUE;
    while (blobSize > 0) {
      IterateResult result = iterate(tileGrid, dSet);
      dSet = result.dSet;
      blobSize = result.blobSize;
    }

    System.out.println(tileGrid);

    System.out.println("cost is " + tileGrid.getCost());
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
