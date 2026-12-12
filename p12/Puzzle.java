package dev.advent;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.google.common.math.LongMath;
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

public class Puzzle {
  static Pattern ROOM_NAME_PATTERN = Pattern.compile("Room \\\"(\\w)\\\":");

  static int ROOM_SIZE = 19;// 5; // 19
  
  record Grid(char[][] grid) {
    boolean isValid(Point p) {
      if (p.x < 0 || p.x >= ROOM_SIZE || p.y < 0 || p.y >= ROOM_SIZE) return false;
      return grid[p.x][p.y] == '.';
    }
  }
  record Room(String name, Grid recursive, Grid mundane) {}

  enum Direction {
    NORTH(0),
    SOUTH(1),
    EAST(2),
    WEST(3);

    private int number;
    private Direction(int number) {
      this.number = number;
    }

    public int asInt() { return number; }
    public Direction invert() {
      return switch(this) {
        case NORTH -> SOUTH;
        case SOUTH -> NORTH;
        case EAST -> WEST;
        case WEST -> EAST;
      };
    }
  }

  record DirectionPair(Direction d1, Direction d2) {
    static DirectionPair create(Direction d1, Direction d2) {
      if (d1 == d2) {
        throw new RuntimeException("nope!");
      }

      if (d1 == Direction.NORTH) {
        return new DirectionPair(Direction.NORTH, d2);
      } else if (d2 == Direction.NORTH) {
        return new DirectionPair(Direction.NORTH, d1);
      } else if (d1 == Direction.SOUTH) {
        return new DirectionPair(Direction.SOUTH, d2);
      } else if (d2 == Direction.SOUTH) {
        return new DirectionPair(Direction.SOUTH, d1);
      } else if (d1 == Direction.EAST) {
        return new DirectionPair(Direction.EAST, d2);
      } else if (d2 == Direction.EAST) {
        return new DirectionPair(Direction.EAST, d1);
      } else {
        throw new RuntimeException("oops");
      }
    }
  }

  record Point(int x, int y) {}
  record DoorPair(long in, long out) {}
  record DirectedDoorPair(DirectionPair directionPair, DoorPair door) {}

  record DirectedDoor(Direction direction, Long door) {
    public DirectedDoor invert() {
      return new DirectedDoor(direction.invert(), door);
    }
  }
  public static class RoomNode {
    private int depth;
    private long total;
    private Multimap<Direction, DirectedDoor> directedDoors;
    private Map<DirectedDoor, Map<DirectedDoor, Long>> directionToDoorToStepMap;

    public RoomNode(int depth) {
      this.depth = depth;
      this.directedDoors = HashMultimap.create();
      this.directionToDoorToStepMap = new HashMap<>();

      this.total = LongMath.pow(ROOM_SIZE, depth);
    }

    public List<DirectedDoor> getDirectedDoors(Direction d) {
      return new ArrayList<>(directedDoors.get(d));
    }

    public Map<DirectedDoor, Long> getDestinations(DirectedDoor dd) {
      return directionToDoorToStepMap.getOrDefault(dd, new HashMap<>());
    }

    private void insert(DirectedDoor fromDirectedDoor, DirectedDoor toDirectedDoor, long steps) {
      if (!directionToDoorToStepMap.containsKey(fromDirectedDoor)) {
        directionToDoorToStepMap.put(fromDirectedDoor, new HashMap<>());
      }

      Map<DirectedDoor, Long> scoreMap = directionToDoorToStepMap.get(fromDirectedDoor);
      if (scoreMap.containsKey(toDirectedDoor)) {
        scoreMap.put(toDirectedDoor, Math.min(steps, scoreMap.get(toDirectedDoor)));
      } else {
        scoreMap.put(toDirectedDoor, steps);
      }
    }

    void add(Direction fromDirection, long fromDoor, Direction toDirection, long toDoor, long steps) {
      if (fromDoor >= total || toDoor >= total) {
        throw new RuntimeException("Got fromDoor " + fromDoor + " and toDoor " + toDoor + " with depth " + depth + " expecting at most " + total);
      }

      DirectedDoor fromDirectedDoor = new DirectedDoor(fromDirection, fromDoor);
      DirectedDoor toDirectedDoor = new DirectedDoor(toDirection, toDoor);
      directedDoors.put(fromDirection, fromDirectedDoor);
      directedDoors.put(toDirection, toDirectedDoor);
      insert(fromDirectedDoor, toDirectedDoor, steps);
      insert(toDirectedDoor, fromDirectedDoor, steps);
    }

    public String toString() {
      return "RoomNode\n"
        + "Depth: " + depth + "\n\n"
        + "DirectedDoors: " + directedDoors + "\n\n"
        + "DirectionToDoorToStepMap: " + directionToDoorToStepMap + "\n";
    }
  }

  public static int[][] fillGridMundane(Grid grid, Point start) {
    int[][] counts = new int[ROOM_SIZE][ROOM_SIZE];
    Set<Point> seen = new HashSet<>();
    List<Point> pending = new ArrayList<>();
    seen.add(start);
    pending.add(start);

    int steps = 0;
    while (!pending.isEmpty()) {

      List<Point> nextPending = new ArrayList<>();
      for (Point p : pending) {
        counts[p.x][p.y] = steps;
        Point north = new Point(p.x, p.y - 1);
        Point east = new Point(p.x + 1, p.y);
        Point south = new Point(p.x, p.y + 1);
        Point west = new Point(p.x - 1, p.y);

        if (!seen.contains(north)) {
          seen.add(north);
          if (grid.isValid(north)) {
            nextPending.add(north);
          }
        }

        if (!seen.contains(east)) {
          seen.add(east);
          if (grid.isValid(east)) {
            nextPending.add(east);
          }
        }

        if (!seen.contains(south)) {
          seen.add(south);
          if (grid.isValid(south)) {
            nextPending.add(south);
          }
        }

        if (!seen.contains(west)) {
          seen.add(west);
          if (grid.isValid(west)) {
            nextPending.add(west);
          }
        }
      }
      steps++;
      pending = nextPending;
    }

    return counts;
  }

  public static RoomNode fromMundane(Room room) {
    Map<DirectionPair, Long> steps = new HashMap<>();

    Point north = new Point(ROOM_SIZE / 2, 0);
    Point south = new Point(ROOM_SIZE / 2, ROOM_SIZE - 1);
    Point east = new Point(ROOM_SIZE - 1, ROOM_SIZE / 2);
    Point west = new Point(0, ROOM_SIZE / 2);
    DoorPair doorPair = new DoorPair(0, 0);
    RoomNode roomNode = new RoomNode(0);

    // Start north
    int[][] northCounts = fillGridMundane(room.mundane, north);
    if (northCounts[east.x][east.y] > 0) {
      roomNode.add(Direction.NORTH, 0, Direction.EAST, 0, northCounts[east.x][east.y]);
    }
    if (northCounts[west.x][west.y] > 0) {
      roomNode.add(Direction.NORTH, 0, Direction.WEST, 0, northCounts[west.x][west.y]);
    }
    if (northCounts[south.x][south.y] > 0) {
      roomNode.add(Direction.NORTH, 0, Direction.SOUTH, 0, northCounts[south.x][south.y]);
    }

    // Start south
    int[][] southCounts = fillGridMundane(room.mundane, south);
    if (southCounts[east.x][east.y] > 0) {
      roomNode.add(Direction.SOUTH, 0, Direction.EAST, 0, southCounts[east.x][east.y]);
    }
    if (southCounts[west.x][west.y] > 0) {
      roomNode.add(Direction.SOUTH, 0, Direction.WEST, 0, southCounts[west.x][west.y]);
    }

    // Start east
    int[][] eastCounts = fillGridMundane(room.mundane, east);
    if (eastCounts[west.x][west.y] > 0) {
      roomNode.add(Direction.EAST, 0, Direction.WEST, 0, eastCounts[west.x][west.y]);
    }

    return roomNode;
  }

  record PointedDoor(Point p, DirectedDoor d) {}

  public static List<PointedDoor> generateStartingPoints(Map<String, Room> roomMap, Map<String, RoomNode> roomNodeMap, String roomName) {
    List<PointedDoor> startingPoints = new ArrayList<>();
    Room room = roomMap.get(roomName);

    for (Direction direction : Direction.values()) {
      for (int i = 0; i < ROOM_SIZE; i++) {
        int x = switch (direction) {
          case Direction.NORTH -> i;
          case Direction.SOUTH -> i;
          case Direction.EAST -> ROOM_SIZE - 1;
          case Direction.WEST -> 0;
        };
        int y = switch (direction) {
          case Direction.NORTH -> 0;
          case Direction.SOUTH -> ROOM_SIZE - 1;
          case Direction.EAST -> i;
          case Direction.WEST -> i;
        };

        String nextRoomName = String.valueOf(room.recursive.grid[x][y]);
       // int offset = multiplier * i;
        RoomNode roomNode = roomNodeMap.get(nextRoomName);
        List<DirectedDoor> directedDoors = roomNode.getDirectedDoors(direction);
        for (DirectedDoor directedDoor : directedDoors) {
          startingPoints.add(new PointedDoor(new Point(x, y), directedDoor));
        }
      }
    }
    return startingPoints;
  }

  public static boolean isEdge(DirectedDoor targetDoor, Point p) {
    return (targetDoor.direction == Direction.NORTH && p.y == 0)
        || (targetDoor.direction == Direction.SOUTH && p.y == ROOM_SIZE - 1)
        || (targetDoor.direction == Direction.EAST && p.x == ROOM_SIZE - 1)
        || (targetDoor.direction == Direction.WEST && p.x == 0);
  }

  public static long getDoorOffset(Point p, long multiplier, Direction d) {
    switch (d) {
      case NORTH:
      case SOUTH:
        return multiplier * p.x;
      case EAST:
      case WEST:
      default:
        return multiplier * p.y;
    }
  }

  public static boolean isValidPoint(Point p) {
    return p.x >= 0 && p.y >= 0 && p.x < ROOM_SIZE && p.y < ROOM_SIZE;
  }

  public static void iterate(Point nextP, DirectedDoor targetDoor, Direction nextD, Room startRoom, long cost, Map<String, RoomNode> roomNodeMap, Map<PointedDoor, Long> seenCosts, PriorityQueue<PointedDoorWithCost> pending) {
    if (isValidPoint(nextP)) {
      String nextRoomName = String.valueOf(startRoom.recursive.grid[nextP.x][nextP.y]);
      RoomNode nextRoomNode = roomNodeMap.get(nextRoomName);
      List<DirectedDoor> directedDoors = nextRoomNode.getDirectedDoors(nextD.invert());
      if (directedDoors.contains(targetDoor.invert())) {
        PointedDoor nextDoor = new PointedDoor(nextP, targetDoor.invert());
        if (!seenCosts.containsKey(nextDoor) || seenCosts.get(nextDoor) > cost) {
          seenCosts.put(nextDoor, cost);
          pending.add(new PointedDoorWithCost(nextDoor, cost));
        }
      }
    }
  }

  record PointedDoorWithCost(PointedDoor pd, long cost) {}
  public static RoomNode fillGridRecursive(Map<String, Room> roomMap, Map<String, RoomNode> roomNodeMap, String startRoomName, int depth) {
    long multiplier = LongMath.pow(ROOM_SIZE, (depth - 1));
    Room startRoom = roomMap.get(startRoomName);
    RoomNode roomNode = new RoomNode(depth);

    List<PointedDoor> startingPoints = generateStartingPoints(roomMap, roomNodeMap, startRoomName);
    for (PointedDoor startPoint : startingPoints) {
      Map<PointedDoor, Long> seenCosts = new HashMap<>();
      PriorityQueue<PointedDoorWithCost> pending = new PriorityQueue<>(Comparator.comparingLong(s -> s.cost));
      pending.add(new PointedDoorWithCost(startPoint, 0L));
      seenCosts.put(startPoint, 0L);

      while (!pending.isEmpty()) {
        PointedDoorWithCost pdc = pending.poll();
        PointedDoor pd = pdc.pd; 
        if (pdc.cost > seenCosts.get(pd)) continue;

        RoomNode pdRoomNode = roomNodeMap.get(String.valueOf(startRoom.recursive.grid[pd.p.x][pd.p.y]));
        Map<DirectedDoor, Long> destinations = pdRoomNode.getDestinations(pd.d);
        //System.out.println("destinations " + destinations);
        for (DirectedDoor targetDoor : destinations.keySet()) {
          if (isEdge(targetDoor, pd.p)) {
            // Add to roomnode
            long srcDoorNumber = getDoorOffset(startPoint.p, multiplier, startPoint.d.direction) + startPoint.d.door;
            long destDoorNumber = getDoorOffset(pd.p, multiplier, targetDoor.direction.invert()) + targetDoor.door;
            roomNode.add(startPoint.d.direction, srcDoorNumber, targetDoor.direction, destDoorNumber, seenCosts.get(pd) + destinations.get(targetDoor));
          } else {
            // See where else we can go
            long cost = seenCosts.get(pd) + destinations.get(targetDoor) + 1;
            Point nextPoint = switch (targetDoor.direction) {
              case Direction.NORTH -> new Point(pd.p.x, pd.p.y - 1);
              case Direction.SOUTH -> new Point(pd.p.x, pd.p.y + 1);
              case Direction.EAST -> new Point(pd.p.x + 1, pd.p.y);
              case Direction.WEST -> new Point(pd.p.x - 1, pd.p.y);
            };
            iterate(nextPoint, targetDoor, targetDoor.direction, startRoom, cost, roomNodeMap, seenCosts, pending);
          }
        }
      }
    }

    return roomNode;
  }

  public static long calculateAnswer(Map<String, RoomNode> roomNodeMap) {
    RoomNode roomNode = roomNodeMap.get("T");
    long answer = Long.MAX_VALUE;
    List<DirectedDoor> entrances = roomNode.getDirectedDoors(Direction.WEST);
    for (DirectedDoor entrance : entrances) {
      Map<DirectedDoor, Long> dests = roomNode.getDestinations(entrance);
      for (DirectedDoor dest : dests.keySet()) {
        if (dest.direction == Direction.EAST) {
          answer = Math.min(answer, dests.get(dest));
        }
      }
    }

    return answer;
  }
    
  public static void main(String[] args) throws Exception {
    final List<String> lines = Helper.loadFile("_main/p12/input.txt");
    Clock clock = Clock.systemUTC();
    long startTime = clock.millis();

    List<Room> rooms = new ArrayList<>();
    Map<String, Room> roomMap = new HashMap<>();
    for (int i = 0; i < lines.size(); i += (2 * ROOM_SIZE + 5)) {
      Matcher m = ROOM_NAME_PATTERN.matcher(lines.get(i));
      if (!m.find()) {
        throw new RuntimeException(lines.get(i));
      }
      String name = m.group(1);

      List<String> recursiveLines = lines.subList(2 + i, 2 + i + ROOM_SIZE);
      List<String> mundaneLines = lines.subList(2 + 1 + i + ROOM_SIZE, 2 + 1 + i + 2 * ROOM_SIZE);

      char[][] recursiveGrid = Helper.readCharGrid(recursiveLines);
      char[][] mundaneGrid = Helper.readCharGrid(mundaneLines);

      Room room = new Room(name, new Grid(recursiveGrid), new Grid(mundaneGrid));
      rooms.add(room);
      roomMap.put(name, room);
    }

    List<Map<String, RoomNode>> roomNodeLayers = new ArrayList<>();
    {
      Map<String, RoomNode> roomNodeMap = new HashMap<>();
      for (Room room : roomMap.values()) {
        RoomNode rn = fromMundane(room);
        roomNodeMap.put(room.name, rn);
      }
      roomNodeLayers.add(roomNodeMap);
    }

    for (int i = 0; i <= 8; i++) {
      Map<String, RoomNode> previousRoomNodeMap = roomNodeLayers.get(i);
      Map<String, RoomNode> roomNodeMap = new HashMap<>();
      for (Room room : roomMap.values()) {
        RoomNode rn = fillGridRecursive(roomMap, previousRoomNodeMap, room.name, i + 1);
        roomNodeMap.put(room.name, rn);
      }
      roomNodeLayers.add(roomNodeMap);
    }

    Map<String, RoomNode> nodeMapToTest = roomNodeLayers.get(roomNodeLayers.size() - 1);
    long answer = calculateAnswer(roomNodeLayers.get(roomNodeLayers.size() - 1));

  //  System.out.println(nodeMapToTest);
    
    System.out.println("answer is " + answer);     
    
    System.out.println("time taken " + (clock.millis() - startTime) + "ms");
  }
}
