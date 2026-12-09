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
      StringBuilder sb = new StringBuilder();
      sb.append("TileGrid\n");
      for (int y = 0; y < maxY; y++) {
        sb.append("\t");
        for (int x = 0; x < maxX; x++) {
          sb.append(grid[x][y]);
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
  }

  public static long iterate(TileGrid tileGrid) {
    return 0;
  }
 
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p9/input.txt");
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

    /*long answer = 0;
    for (String line : lines) {
      System.out.println(line);
      answer += calculate(line);
    }
    */
    System.out.println(tileGrid);

    System.out.println("cost is " + tileGrid.getCost());
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
