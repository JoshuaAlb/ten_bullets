import javalib.worldimages.*;
import javalib.funworld.*;
import java.util.Random;
import java.awt.*;

/**
 * Holds static configuration values used throughout the game.
 * This includes window dimensions, spawn rates, and visual properties.
 * All values are final and cannot be modified during runtime.
 */
class GameConstants {
  /** Width of the game window in pixels */
  static final int WIDTH = 500;
  
  /** Height of the game window in pixels */
  static final int HEIGHT = 300;
  
  /** Game tick rate: number of ticks per second (28 ticks/second) */
  static final double TICK_RATE = 1.0 / 28.0;
  
  /** Frequency of ship spawning in ticks (every 28 ticks) */
  static final int SHIP_SPAWN_FREQUENCY = 28;
  
  /** Radius of spawned ships in pixels */
  static final int SHIP_RADIUS = HEIGHT / 30;
  
  /** Safe spawn margin from top and bottom of screen in pixels */
  static final int SPAWN_MARGIN = HEIGHT / 7;
  
  /** Color used for HUD text */
  static final Color FONT_COLOR = Color.BLACK;
  
  /** Font size for HUD text in points */
  static final int FONT_SIZE = 13;
}

/**
 * IList interface represents a generic immutable linked list with functional operations.
 * Supports filtering, mapping, folding, and other list operations using functional interfaces.
 * 
 * @param <T> The type of elements stored in this list
 */
interface IList<T> {
  /**
   * Returns a new list containing only elements that satisfy the given predicate.
   * 
   * @param pred The predicate to test each element
   * @return A new filtered list
   */
  IList<T> filter(IPred<T> pred);

  /**
   * Returns a new list by applying a function to each element.
   * 
   * @param <U> The type of elements in the returned list
   * @param func The function to apply to each element
   * @return A new list with transformed elements
   */
  <U> IList<U> map(IFunc<T, U> func);

  /**
   * Reduces the list to a single value using a fold function and base value.
   * Processes elements from right to left.
   * 
   * @param <U> The type of the result
   * @param func The fold function that combines an element with an accumulator
   * @param base The initial accumulator value
   * @return The folded result
   */
  <U> U foldr(IFoldFunc<T, U> func, U base);

  /**
   * Appends another list to this list.
   * 
   * @param other The list to append
   * @return A new list with other appended to this list
   */
  IList<T> append(IList<T> other);

  /**
   * Checks if any element in the list satisfies the given predicate.
   * 
   * @param pred The predicate to test
   * @return true if at least one element satisfies the predicate, false otherwise
   */
  boolean exists(IPred<T> pred);

  /**
   * Returns the number of elements in this list.
   * 
   * @return The length of this list
   */
  int length();

  /**
   * Checks if this list is empty.
   * 
   * @return true if the list contains no elements, false otherwise
   */
  boolean isEmpty();
}

/**
 * MtList (empty list) represents the end of a linked list.
 * All operations on an empty list return base values or empty lists.
 * 
 * @param <T> The type of elements (unused in empty list)
 */
class MtList<T> implements IList<T> {
  public IList<T> filter(IPred<T> pred) {
    return this;
  }

  public <U> IList<U> map(IFunc<T, U> func) {
    return new MtList<U>();
  }

  public <U> U foldr(IFoldFunc<T, U> func, U base) {
    return base;
  }

  public IList<T> append(IList<T> other) {
    return other;
  }

  public boolean exists(IPred<T> pred) {
    return false;
  }

  public int length() {
    return 0;
  }

  public boolean isEmpty() {
    return true;
  }
}

/**
 * ConsList (cons cell) represents a node in a linked list containing an element and a reference to the rest.
 * Implements immutable functional list operations.
 * 
 * @param <T> The type of elements stored in this list
 */
class ConsList<T> implements IList<T> {
  /** The first element of this list node */
  T first;
  
  /** The rest of the list after the first element */
  IList<T> rest;

  /**
   * Constructs a new cons cell with the given first element and rest of list.
   * 
   * @param first The first element
   * @param rest The rest of the list
   */
  ConsList(T first, IList<T> rest) {
    this.first = first;
    this.rest = rest;
  }

  public IList<T> filter(IPred<T> pred) {
    if (pred.apply(this.first)) {
      return new ConsList<T>(this.first, this.rest.filter(pred));
    } else {
      return this.rest.filter(pred);
    }
  }

  public <U> IList<U> map(IFunc<T, U> func) {
    return new ConsList<U>(func.apply(this.first), this.rest.map(func));
  }

  public <U> U foldr(IFoldFunc<T, U> func, U base) {
    return func.apply(this.first, this.rest.foldr(func, base));
  }

  public IList<T> append(IList<T> other) {
    return new ConsList<T>(this.first, this.rest.append(other));
  }

  public boolean exists(IPred<T> pred) {
    return pred.apply(this.first) || this.rest.exists(pred);
  }

  public int length() {
    return 1 + this.rest.length();
  }

  public boolean isEmpty() {
    return false;
  }
}

/**
 * IPred represents a predicate (boolean-valued function) that tests an element.
 * 
 * @param <T> The type of element to test
 */
interface IPred<T> {
  /**
   * Applies the predicate to an item.
   * 
   * @param item The item to test
   * @return true if the item satisfies the predicate, false otherwise
   */
  boolean apply(T item);
}

/**
 * IFunc represents a function that transforms an element from one type to another.
 * 
 * @param <T> The input type
 * @param <U> The output type
 */
interface IFunc<T, U> {
  /**
   * Applies the function to transform an item.
   * 
   * @param item The item to transform
   * @return The transformed result
   */
  U apply(T item);
}

/**
 * IFoldFunc represents a function used in fold operations that combines an element with an accumulator.
 * 
 * @param <T> The type of list elements
 * @param <U> The type of the accumulator and result
 */
interface IFoldFunc<T, U> {
  /**
   * Combines an element with an accumulator value.
   * 
   * @param item The current element from the list
   * @param accumulator The accumulated value so far
   * @return The new accumulated value
   */
  U apply(T item, U accumulator);
}

/**
 * Bullet class represents a projectile in the game that moves in a direction and can collide with ships.
 * Each bullet tracks its position, angle, generation (for explosions), radius, and speed.
 * Bullets can split into multiple bullets upon hitting a ship.
 */
class Bullet {
  /** The current position of the bullet on screen */
  Posn position;
  
  /** The direction the bullet travels in radians (0 = right, π/2 = down, π = left, 3π/2 = up) */
  double angle;
  
  /** The generation number (0 for player-fired bullets, increases with splits) */
  int generation;
  
  /** The radius of the bullet in pixels */
  double radius;
  
  /** The speed of the bullet in pixels per tick */
  double speed;

  /** Initial radius for generation 0 bullets in pixels */
  static double INITIAL_RADIUS = 2;
  
  /** Additional radius added per generation in pixels */
  static double RADIUS_INCREMENT = 2;
  
  /** Maximum radius a bullet can reach in pixels */
  static double MAX_RADIUS = 10;
  
  /** Base speed for all bullets in pixels per tick */
  static double BASE_SPEED = 8;
  
  /** Color used to draw bullets */
  static Color COLOR = Color.PINK;
  
  /** Path to the bullet sprite image file */
  static String IMAGE_PATH = "assets/bullet.png";

  /**
   * Full constructor for a Bullet with all properties specified.
   * 
   * @param position The starting position of the bullet
   * @param angle The direction of movement in radians
   * @param generation The generation number (0 for initial bullets)
   * @param radius The radius of the bullet in pixels
   * @param speed The speed of movement in pixels per tick
   */
  Bullet(Posn position, double angle, int generation, double radius, double speed) {
    this.position = position;
    this.angle = angle;
    this.generation = generation;
    this.radius = radius;
    this.speed = speed;
  }

  /**
   * Constructor for a Bullet with position, angle, and generation.
   * Radius and speed are calculated based on the generation number.
   * 
   * @param position The starting position of the bullet
   * @param angle The direction of movement in radians
   * @param generation The generation number (determines size and speed scaling)
   */
  Bullet(Posn position, double angle, int generation) {
    this(position, angle, generation,
      Math.min(INITIAL_RADIUS + generation * RADIUS_INCREMENT, MAX_RADIUS),
      BASE_SPEED);
  }

  /**
   * Factory method to create a bullet fired by the player.
   * Player bullets always move upward (negative Y direction) with generation 0.
   * 
   * @param position The starting position of the bullet
   * @return A new player-fired bullet
   */
  static Bullet createPlayerBullet(Posn position) {
    return new Bullet(position, -Math.PI / 2, 0);
  }

  /**
   * Updates the bullet's position based on its current angle and speed.
   * Returns a new bullet with updated position (maintains immutability).
   * 
   * @return A new bullet at the updated position
   */
  Bullet move() {
    double dx = Math.cos(this.angle) * this.speed;
    double dy = Math.sin(this.angle) * this.speed;
    return new Bullet(new Posn((int) (this.position.x + dx), (int) (this.position.y + dy)),
      this.angle, this.generation, this.radius, this.speed);
  }

  /**
   * Checks if the bullet has moved beyond the screen boundaries.
   * A bullet is considered off-screen if its position exceeds the given dimensions by its radius.
   * 
   * @param width The width of the game window
   * @param height The height of the game window
   * @return true if the bullet is completely off-screen, false otherwise
   */
  boolean isOffScreen(int width, int height) {
    return this.position.x < -this.radius || this.position.x > width + this.radius ||
      this.position.y < -this.radius || this.position.y > height + this.radius;
  }

  /**
   * Creates multiple bullets in a circular explosion pattern when this bullet hits a ship.
   * The number of bullets equals the next generation number + 1.
   * 
   * @return A list of new bullets spreading outward in all directions
   */
  IList<Bullet> explode() {
    int nextGeneration = this.generation + 1;
    int numBullets = nextGeneration + 1;
    return this.explodeHelper(0, numBullets, new MtList<Bullet>());
  }

  /**
   * Recursively helper method that creates bullets at evenly distributed angles.
   * Each bullet starts at this bullet's position with the next generation number.
   * 
   * @param i The current bullet index being created
   * @param numBullets The total number of bullets to create
   * @param acc The accumulated list of bullets created so far
   * @return The complete list of explosion bullets
   */
  IList<Bullet> explodeHelper(int i, int numBullets, IList<Bullet> acc) {
    if (i >= numBullets) {
      return acc;
    } else {
      double newAngle = i * (2 * Math.PI / numBullets);
      int nextGeneration = this.generation + 1;
      Bullet newBullet = new Bullet(new Posn(this.position.x, this.position.y), newAngle,
        nextGeneration);
      return this.explodeHelper(i + 1, numBullets, new ConsList<Bullet>(newBullet, acc));
    }
  }

  /**
   * Creates a WorldImage representation of this bullet for drawing on screen.
   * Attempts to load a sprite image; if unavailable, falls back to a simple circle.
   * 
   * @return A WorldImage representing this bullet
   */
  WorldImage draw() {
    try {
      return new FromFileImage(IMAGE_PATH);
    } catch (Exception e) {
      // Fallback to circle if image not found
      return new CircleImage((int) this.radius, "solid", COLOR);
    }
  }

  /**
   * Checks if this bullet has collided with a given ship.
   * Collision is detected using circular bounding boxes (distance between centers).
   * 
   * @param ship The ship to check collision against
   * @return true if the distance between centers is less than the sum of their radii
   */
  boolean collidesWith(Ship ship) {
    double distance = Math.hypot(
      this.position.x - ship.position.x,
      this.position.y - ship.position.y
    );
    return distance <= (this.radius + ship.radius);
  }
}

/**
 * Ship class represents an enemy that moves horizontally across the screen.
 * Ships enter from the left or right edge and move toward the opposite side.
 * They can be destroyed when hit by bullets.
 */
class Ship {
  /** The current position of the ship on screen */
  Posn position;
  
  /** The horizontal velocity of the ship (negative = moving left, positive = moving right) */
  double velocity;
  
  /** The radius of the ship in pixels for collision detection */
  double radius;

  /** Color used to draw ships */
  static final Color COLOR = Color.CYAN;
  
  /** Speed of ships in pixels per tick (half of bullet speed) */
  static final double SPEED = 4;
  
  /** Path to the ship sprite image file */
  static String IMAGE_PATH = "assets/ship.png";

  /**
   * Full constructor for a Ship with all properties specified.
   * 
   * @param position The starting position of the ship
   * @param velocity The horizontal velocity (negative for left, positive for right)
   * @param radius The collision radius in pixels
   */
  Ship(Posn position, double velocity, double radius) {
    this.position = position;
    this.velocity = velocity;
    this.radius = radius;
  }

  /**
   * Constructor for a Ship with position and velocity.
   * Radius defaults to 10 pixels.
   * 
   * @param position The starting position of the ship
   * @param velocity The horizontal velocity (negative for left, positive for right)
   */
  Ship(Posn position, double velocity) {
    this(position, velocity, 10); // Default radius
  }

  /**
   * Updates the ship's position based on its velocity.
   * Returns a new ship at the updated position (maintains immutability).
   * 
   * @return A new ship at the updated position
   */
  Ship move() {
    return new Ship(
      new Posn((int) (this.position.x + this.velocity), this.position.y),
      this.velocity, this.radius
    );
  }

  /**
   * Checks if the ship has moved beyond the screen boundaries.
   * Takes into account the ship's direction of travel.
   * 
   * @param width The width of the game window
   * @param height The height of the game window (unused but included for consistency)
   * @return true if the ship has completely left the screen, false otherwise
   */
  boolean isOffScreen(int width, int height) {
    return (this.velocity > 0 && this.position.x > width + this.radius) ||
      (this.velocity < 0 && this.position.x < -this.radius);
  }

  /**
   * Creates a WorldImage representation of this ship for drawing on screen.
   * Attempts to load a sprite image; if unavailable, falls back to a simple circle.
   * 
   * @return A WorldImage representing this ship
   */
  WorldImage draw() {
    try {
      return new FromFileImage(IMAGE_PATH);
    } catch (Exception e) {
      // Fallback to circle if image not found
      return new CircleImage((int) this.radius, "solid", COLOR);
    }
  }
}

/**
 * TowerDefenseWorld class manages the game state and implements the main game loop.
 * It handles bullet and ship movement, collisions, spawning, and rendering.
 * The world extends the javalib World class to support big-bang game events.
 */
class TowerDefenseWorld extends World {
  /** List of all active bullets currently in the game */
  IList<Bullet> bullets;
  
  /** List of all active ships currently in the game */
  IList<Ship> ships;
  
  /** Number of bullets the player has remaining to fire */
  int bulletsLeft;
  
  /** Number of ships destroyed by the player so far */
  int shipsDestroyed;
  
  /** Game tick counter for timing events like ship spawning */
  int tickCount;
  
  /** Random number generator for ship spawning and positioning */
  Random rand;

  /**
   * Full constructor for TowerDefenseWorld with all game state specified.
   * Used primarily for testing with specific game states.
   * 
   * @param bullets The list of active bullets
   * @param ships The list of active ships
   * @param bulletsLeft The number of bullets remaining
   * @param shipsDestroyed The number of ships destroyed
   * @param tickCount The current game tick count
   * @param rand The random number generator for consistent testing
   */
  TowerDefenseWorld(IList<Bullet> bullets, IList<Ship> ships, int bulletsLeft,
                    int shipsDestroyed, int tickCount, Random rand) {
    this.bullets = bullets;
    this.ships = ships;
    this.bulletsLeft = bulletsLeft;
    this.shipsDestroyed = shipsDestroyed;
    this.tickCount = tickCount;
    this.rand = rand;
  }

  /**
   * Constructor for creating a new game with a specified number of starting bullets.
   * All other game state is initialized to empty (no bullets or ships, no ships destroyed).
   * Uses a new random instance for non-deterministic behavior.
   * 
   * @param bulletsLeft The number of bullets the player starts with
   */
  TowerDefenseWorld(int bulletsLeft) {
    this(new MtList<Bullet>(), new MtList<Ship>(), bulletsLeft, 0, 0, new Random());
  }

  /**
   * Constructor for testing with a specific random number generator.
   * Allows for reproducible random behavior during testing.
   * 
   * @param bulletsLeft The number of bullets the player starts with
   * @param rand The random number generator to use (enables deterministic testing)
   */
  TowerDefenseWorld(int bulletsLeft, Random rand) {
    this(new MtList<Bullet>(), new MtList<Ship>(), bulletsLeft, 0, 0, rand);
  }

  /**
   * Spawns new ships at the spawn frequency interval.
   * Creates 1-3 random ships at the left or right edge at random Y positions.
   * 
   * @return A new world state with spawned ships added, or unchanged world if not spawn time
   */
  TowerDefenseWorld spawnShips() {
    if (this.tickCount % GameConstants.SHIP_SPAWN_FREQUENCY == 0) {
      int numShips = this.rand.nextInt(3) + 1; // 1-3 ships
      IList<Ship> newShips = this.createShips(numShips, new MtList<Ship>());

      return new TowerDefenseWorld(this.bullets, this.appendShips(this.ships, newShips),
        this.bulletsLeft, this.shipsDestroyed, this.tickCount, this.rand);
    }
    else {return this;}
  }

  /**
   * Recursively helper method that creates ships with random starting positions.
   * Each ship starts at the edge of the screen (left or right) and a random Y position.
   * 
   * @param remaining The number of ships still to be created
   * @param acc The accumulated list of ships created so far
   * @return The complete list of spawned ships
   */
  IList<Ship> createShips(int remaining, IList<Ship> acc) {
    if (remaining <= 0) {
      return acc;
    } else {
      boolean fromLeft = this.rand.nextBoolean();
      int x = fromLeft ? -GameConstants.SHIP_RADIUS : GameConstants.WIDTH +
        GameConstants.SHIP_RADIUS;
      double velocity = fromLeft ? Ship.SPEED : -Ship.SPEED;

      // Random Y within allowed range
      int minY = GameConstants.SPAWN_MARGIN;
      int maxY = GameConstants.HEIGHT - GameConstants.SPAWN_MARGIN;
      int y = minY + this.rand.nextInt(maxY - minY);

      Ship newShip = new Ship(new Posn(x, y), velocity, GameConstants.SHIP_RADIUS);
      return this.createShips(remaining - 1, new ConsList<Ship>(newShip, acc));
    }
  }

  /**
   * Recursively appends two ship lists together.
   * Maintains the order of ships from list1 followed by list2.
   * 
   * @param list1 The first list of ships
   * @param list2 The second list of ships to append
   * @return A new list with list2 appended to list1
   */
  IList<Ship> appendShips(IList<Ship> list1, IList<Ship> list2) {
    if (list1.isEmpty()) {
      return list2;
    } else {
      ConsList<Ship> cons = (ConsList<Ship>) list1;
      return new ConsList<Ship>(cons.first, this.appendShips(cons.rest, list2));
    }
  }

  /**
   * Updates the positions of all active bullets based on their velocity and direction.
   * 
   * @return A new world state with all bullets moved
   */
  TowerDefenseWorld moveBullets() {
    IList<Bullet> movedBullets = this.bullets.map(new IFunc<Bullet, Bullet>() {
      public Bullet apply(Bullet bullet) {return bullet.move();}});
    return new TowerDefenseWorld(
      movedBullets, this.ships, this.bulletsLeft, this.shipsDestroyed, this.tickCount, this.rand);
  }

  /**
   * Updates the positions of all active ships based on their velocity.
   * 
   * @return A new world state with all ships moved
   */
  TowerDefenseWorld moveShips() {
    IList<Ship> movedShips = this.ships.map(new IFunc<Ship, Ship>() {
      public Ship apply(Ship ship) {
        return ship.move();
      }
    });
    return new TowerDefenseWorld(
      this.bullets, movedShips, this.bulletsLeft, this.shipsDestroyed, this.tickCount, this.rand);
  }

  /**
   * Removes all bullets that have moved beyond the screen boundaries.
   * 
   * @return A new world state with off-screen bullets removed
   */
  TowerDefenseWorld removeOffScreenBullets() {
    IList<Bullet> remainingBullets = this.bullets.filter(new IPred<Bullet>() {
      public boolean apply(Bullet bullet) {
        return !bullet.isOffScreen(GameConstants.WIDTH, GameConstants.HEIGHT);
      }});
    return new TowerDefenseWorld(
      remainingBullets, this.ships, this.bulletsLeft, this.shipsDestroyed, this.tickCount,
      this.rand);
  }

  /**
   * Removes all ships that have moved beyond the screen boundaries.
   * 
   * @return A new world state with off-screen ships removed
   */
  TowerDefenseWorld removeOffScreenShips() {
    IList<Ship> remainingShips = this.ships.filter(new IPred<Ship>() {
      public boolean apply(Ship ship) {
        return !ship.isOffScreen(GameConstants.WIDTH, GameConstants.HEIGHT);
      }});
    return new TowerDefenseWorld(
      this.bullets, remainingShips, this.bulletsLeft, this.shipsDestroyed, this.tickCount,
      this.rand);
  }

  /**
   * Detects and resolves collisions between bullets and ships.
   * Removes bullets that hit ships and creates explosion bullets at the collision point.
   * Removes ships that have been hit by bullets.
   * Updates the ship destruction counter.
   * 
   * @return A new world state with collisions resolved
   */
  TowerDefenseWorld handleCollisions() {
    // Find bullets that hit any ship and ships that are hit by any bullet
    IList<Bullet> hittingBullets = this.bullets.filter(new IPred<Bullet>() {
      public boolean apply(Bullet bullet) {
        return TowerDefenseWorld.this.ships.exists(new IPred<Ship>() {
          public boolean apply(Ship ship) {
            return bullet.collidesWith(ship);
          }});}});

    final IList<Ship> remainingShips = this.ships.filter(new IPred<Ship>() {
      public boolean apply(Ship ship) {
        return !TowerDefenseWorld.this.bullets.exists(new IPred<Bullet>() {
          public boolean apply(Bullet bullet) {
            return bullet.collidesWith(ship);
          }
        });
      }
    });

    // Remove hitting bullets and add explosion bullets
    final IList<Bullet> remainingBullets = this.bullets.filter(new IPred<Bullet>() {
      public boolean apply(Bullet bullet) {
        return !TowerDefenseWorld.this.isBulletInList(bullet, hittingBullets);
      }
    });

    // Add explosion bullets
    IList<Bullet> explosionBullets = this.explodeAllBullets(hittingBullets, new MtList<Bullet>());

    IList<Bullet> allBullets = this.appendBullets(remainingBullets, explosionBullets);

    int newShipsDestroyed = this.shipsDestroyed + (this.ships.length() - remainingShips.length());

    return new TowerDefenseWorld(allBullets, remainingShips, this.bulletsLeft, newShipsDestroyed,
      this.tickCount, this.rand);
  }

  /**
   * Recursively explodes all bullets in a list, creating new bullets from explosions.
   * 
   * @param bullets The list of bullets to explode
   * @param acc The accumulated list of explosion bullets created so far
   * @return A list of all explosion bullets from the input bullets
   */
  IList<Bullet> explodeAllBullets(IList<Bullet> bullets, IList<Bullet> acc) {
    if (bullets.isEmpty()) {
      return acc;
    } else {
      ConsList<Bullet> cons = (ConsList<Bullet>) bullets;
      IList<Bullet> exploded = cons.first.explode();
      IList<Bullet> newAcc = this.appendBullets(acc, exploded);
      return this.explodeAllBullets(cons.rest, newAcc);
    }
  }

  /**
   * Checks if a specific bullet object exists in a list using reference equality.
   * 
   * @param bullet The bullet to search for
   * @param list The list to search in
   * @return true if the bullet is found in the list, false otherwise
   */
  boolean isBulletInList(Bullet bullet, IList<Bullet> list) {
    return list.exists(new IPred<Bullet>() {
      public boolean apply(Bullet b) {
        return b == bullet; // Reference comparison
      }
    });
  }

  /**
   * Recursively appends two bullet lists together.
   * Maintains the order of bullets from list1 followed by list2.
   * 
   * @param list1 The first list of bullets
   * @param list2 The second list of bullets to append
   * @return A new list with list2 appended to list1
   */
  IList<Bullet> appendBullets(IList<Bullet> list1, IList<Bullet> list2) {
    if (list1.isEmpty()) {
      return list2;
    } else {
      ConsList<Bullet> cons = (ConsList<Bullet>) list1;
      return new ConsList<Bullet>(cons.first, this.appendBullets(cons.rest, list2));
    }
  }

  /**
   * Increments the game tick counter by one.
   * Used for timing events like ship spawning.
   * 
   * @return A new world state with tick count incremented
   */
  TowerDefenseWorld updateTickCount() {
    return new TowerDefenseWorld(
      this.bullets, this.ships, this.bulletsLeft, this.shipsDestroyed,
      this.tickCount + 1, this.rand);
  }

  /**
   * Handles one game tick update.
   * Executes all game logic in sequence: spawning ships, moving entities, removing off-screen objects,
   * detecting collisions, and updating the tick counter.
   * Uses a fluent interface for clear chaining of state updates.
   * 
   * @return A new world state after one tick of game logic
   */
  public World onTick() {
    return this.spawnShips().moveBullets().moveShips().removeOffScreenBullets()
      .removeOffScreenShips().handleCollisions().updateTickCount();
  }

  /**
   * Handles keyboard input events.
   * When the space bar is pressed, fires a bullet from the center bottom of the screen
   * if bullets are remaining. Otherwise, ignores all key events.
   * 
   * @param key The key that was pressed
   * @return A new world state with a bullet fired if space bar was pressed, otherwise unchanged world
   */
  public World onKeyEvent(String key) {
    if (key.equals(" ") && this.bulletsLeft > 0) {
      Posn centerBottom = new Posn(
        GameConstants.WIDTH / 2,
        GameConstants.HEIGHT
      );
      Bullet newBullet = Bullet.createPlayerBullet(centerBottom);
      IList<Bullet> newBullets = new ConsList<Bullet>(newBullet, this.bullets);

      return new TowerDefenseWorld(newBullets, this.ships, this.bulletsLeft - 1,
        this.shipsDestroyed, this.tickCount, this.rand);
    }
    return this;
  }

  /**
   * Renders the current game state to a scene.
   * Draws all bullets, ships, and the HUD showing remaining bullets and ships destroyed.
   * 
   * @return A WorldScene representing the visual state of the game
   */
  public WorldScene makeScene() {
    WorldScene scene = this.getEmptyScene();

    // Draw bullets
    scene = this.drawAllBullets(this.bullets, scene);

    // Draw ships
    scene = this.drawAllShips(this.ships, scene);

    // Draw HUD
    String hudText = "Bullets: " + this.bulletsLeft + "  Ships Destroyed: " + this.shipsDestroyed;
    WorldImage hud = new TextImage(hudText, GameConstants.FONT_SIZE, GameConstants.FONT_COLOR);
    scene = scene.placeImageXY(hud, GameConstants.WIDTH / 2, 20);

    return scene;
  }

  /**
   * Recursively draws all bullets on the given scene.
   * Processes each bullet in the list and places its image on the scene.
   * 
   * @param bullets The list of bullets to draw
   * @param scene The scene to draw bullets on
   * @return A scene with all bullets drawn
   */
  private WorldScene drawAllBullets(IList<Bullet> bullets, WorldScene scene) {
    if (bullets.isEmpty()) {
      return scene;
    } else {
      ConsList<Bullet> cons = (ConsList<Bullet>) bullets;
      Bullet bullet = cons.first;
      WorldScene newScene = scene.placeImageXY(bullet.draw(), bullet.position.x, bullet.position.y);
      return this.drawAllBullets(cons.rest, newScene);
    }
  }

  /**
   * Recursively draws all ships on the given scene.
   * Processes each ship in the list and places its image on the scene.
   * 
   * @param ships The list of ships to draw
   * @param scene The scene to draw ships on
   * @return A scene with all ships drawn
   */
  private WorldScene drawAllShips(IList<Ship> ships, WorldScene scene) {
    if (ships.isEmpty()) {
      return scene;
    } else {
      ConsList<Ship> cons = (ConsList<Ship>) ships;
      Ship ship = cons.first;
      WorldScene newScene = scene.placeImageXY(ship.draw(), ship.position.x, ship.position.y);
      return this.drawAllShips(cons.rest, newScene);
    }
  }

  /**
   * Determines if the game should end and returns the appropriate ending scene.
   * The game ends when the player runs out of bullets and all fired bullets are gone.
   * Displays the final score (ships destroyed) on the ending scene.
   * 
   * @return A WorldEnd object indicating whether the game should end and the final scene to display
   */
  public WorldEnd worldEnds() {
    if (this.bulletsLeft == 0 && this.bullets.isEmpty()) {
      String finalText = "Game Over - Final Score: " + this.shipsDestroyed;
      WorldImage finalImage = new TextImage(finalText, 20, Color.RED);
      WorldScene finalScene = this.getEmptyScene()
        .placeImageXY(finalImage, GameConstants.WIDTH / 2, GameConstants.HEIGHT / 2);
      return new WorldEnd(true, finalScene);
    }
    return new WorldEnd(false, this.makeScene());
  }
}

/**
 * ExamplesMyWorldProgram is the entry point for the Tower Defense game.
 * Starts the game with a specified number of initial bullets.
 */
class ExamplesMyWorldProgram {
  /**
   * Main method that initializes and starts the game.
   * Creates a TowerDefenseWorld with 20 starting bullets and launches the game window.
   * 
   * @param args Command-line arguments (unused)
   */
  public static void main(String[] args) {
    int initialBullets = 20;
    TowerDefenseWorld world = new TowerDefenseWorld(initialBullets);
    world.bigBang(GameConstants.WIDTH, GameConstants.HEIGHT, GameConstants.TICK_RATE);
  }
}