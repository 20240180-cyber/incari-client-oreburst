package incari.features.oreburst;

import incari.framework.Category;
import incari.framework.Module;
import incari.framework.event.BlockClick;
import incari.framework.event.Events;
import incari.framework.game.Blocks;
import incari.framework.game.Game;
import incari.framework.setting.Key;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** Mines nearby connected blocks of the same ore type using normal game mining. */
public final class OreBurst extends Module {

    private static final int RADIUS = 5;
    private static final int MAX_BLOCKS = 256;
    private static final int MAX_TICKS_PER_BLOCK = 120;

    private static final int[][] DIRECTIONS = {
        {1, 0, 0}, {-1, 0, 0},
        {0, 1, 0}, {0, -1, 0},
        {0, 0, 1}, {0, 0, -1}
    };

    private final ArrayDeque<Pos> targets = new ArrayDeque<>();
    private final Set<Pos> visited = new HashSet<>();

    private @Nullable Pos current;
    private int targetBlock = Blocks.UNKNOWN;
    private int targetTicks;

    public OreBurst() {
        super("oreburst", "OreBurst",
                "Mines connected nearby blocks of the same ore type.",
                Category.UTILITY);

        toggleKey().set(Key.keyboard(10));

        on(Events.BLOCK_CLICK, this::onBlockClick);
        on(Events.TICK, this::tick);
        on(Events.LEAVE, this::clear);
    }

    private void onBlockClick(BlockClick click) {
        clear();

        Game game = system().game();
        Blocks blocks = game.blocks();

        if (click.state() < 0 || !isOre(blocks.itemId(click.state()))) {
            return;
        }

        targetBlock = blocks.block(click.state());
        Pos origin = new Pos(click.x(), click.y(), click.z());

        ArrayDeque<Pos> search = new ArrayDeque<>();
        search.add(origin);
        visited.add(origin);

        while (!search.isEmpty() && targets.size() < MAX_BLOCKS) {
            Pos pos = search.removeFirst();
            int state = blocks.at(pos.x(), pos.y(), pos.z());

            if (state < 0 || blocks.isAir(state)
                    || blocks.block(state) != targetBlock) {
                continue;
            }

            targets.addLast(pos);

            for (int[] direction : DIRECTIONS) {
                int x = pos.x() + direction[0];
                int y = pos.y() + direction[1];
                int z = pos.z() + direction[2];

                int dx = x - origin.x();
                int dy = y - origin.y();
                int dz = z - origin.z();

                if (dx * dx + dy * dy + dz * dz <= RADIUS * RADIUS) {
                    Pos next = new Pos(x, y, z);
                    if (visited.add(next)) {
                        search.addLast(next);
                    }
                }
            }
        }
    }

    private void tick() {
        if (targets.isEmpty()) {
            return;
        }

        Game game = system().game();
        Blocks blocks = game.blocks();

        if (current == null) {
            Pos next = targets.peekFirst();
            if (next == null) {
                return;
            }

            if (!matches(blocks, next)) {
                targets.removeFirst();
                return;
            }

            if (!game.startDestroyBlock(next.x(), next.y(), next.z())) {
                targets.removeFirst();
                return;
            }

            current = next;
            targetTicks = 0;
            return;
        }

        if (!matches(blocks, current)) {
            targets.removeFirst();
            current = null;
            targetTicks = 0;
            return;
        }

        if (++targetTicks > MAX_TICKS_PER_BLOCK) {
            game.stopDestroyBlock();
            targets.removeFirst();
            current = null;
            targetTicks = 0;
            return;
        }

        game.continueDestroyBlock(
                current.x(), current.y(), current.z());
    }

    private boolean matches(Blocks blocks, Pos pos) {
        int state = blocks.at(pos.x(), pos.y(), pos.z());
        return state >= 0 && !blocks.isAir(state)
                && blocks.block(state) == targetBlock;
    }

    private static boolean isOre(String id) {
        return id.endsWith("_ore")
                || id.equals("minecraft:ancient_debris");
    }

    private void clear() {
                if (current != null) {
            system().game().stopDestroyBlock();
        }
        targets.clear();
        visited.clear();
        current = null;
        targetBlock = Blocks.UNKNOWN;
        targetTicks = 0;
    }

    @Override
    protected void onDisable() {
        clear();
    }

    private record Pos(int x, int y, int z) {}
}
