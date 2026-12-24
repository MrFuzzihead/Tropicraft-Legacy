package net.tropicraft.block;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Leaf-decay policy for Tropicraft's leaf blocks.
 * <p>
 * Vanilla {@code BlockLeaves} only looks four leaf steps away for a supporting log, which is not enough for the wide,
 * branchy Kapok/Mahogany canopies and for the disconnected outer leaves of palm crowns. The policy here keeps the
 * vanilla metadata scheme: the low two bits are the leaf variant, {@code 0x4} marks a leaf as permanent, and {@code
 * 0x8} requests a decay check. World generation writes only the variant bits, so generated leaves stay decayable;
 * {@code onBlockPlaced} marks leaves placed by a player as permanent instead.
 */
public final class LeafDecay {

    /** Low metadata bits holding the leaf variant. */
    public static final int VARIANT_MASK = 0x3;

    /** Metadata bit marking a leaf as permanent. Vanilla decay checks skip it. */
    public static final int PERSISTENT_BIT = 0x4;

    /** Metadata bit requesting a decay check on the next random tick. */
    public static final int DECAY_BIT = 0x8;

    /**
     * Leaf steps a rainforest leaf may travel through other leaves to reach a supporting block. Vanilla allows four;
     * the largest generated canopies (Home Tree branch crowns, Tall Tree top crowns) need up to about fourteen.
     */
    public static final int MAX_LEAF_PATH = 20;

    /**
     * Manhattan radius around a palm leaf within which a palm log counts as support. Palm crowns are intentionally
     * disconnected from the trunk (outer fronds sit up to eleven blocks away in Manhattan distance), so a leaf-path
     * search alone would decay them while the tree is still standing.
     */
    public static final int PALM_LOG_RADIUS = 12;

    /** Manhattan radius around a mahogany log within which breaking it requests decay checks. */
    public static final int MAHOGANY_NOTIFICATION_RADIUS = 16;

    /** Manhattan radius around a palm log within which breaking it requests decay checks. */
    public static final int PALM_NOTIFICATION_RADIUS = PALM_LOG_RADIUS;

    private LeafDecay() {}

    /** Returns {@code metadata} with the variant preserved and the permanent bit set. */
    public static int persistentMetadata(final int metadata) {
        return (metadata & VARIANT_MASK) | PERSISTENT_BIT;
    }

    public static boolean isPersistent(final int metadata) {
        return (metadata & PERSISTENT_BIT) != 0;
    }

    public static boolean hasDecayRequest(final int metadata) {
        return (metadata & DECAY_BIT) != 0;
    }

    /**
     * Requests a decay check for the leaf at the given position, unless it is already persistent. Persistent leaves
     * are left untouched, so vanilla's unconditional decay marking never reaches them.
     */
    public static void requestDecay(final World world, final int x, final int y, final int z) {
        final int metadata = world.getBlockMetadata(x, y, z);
        if (isPersistent(metadata) || hasDecayRequest(metadata)) {
            return;
        }
        world.setBlockMetadataWithNotify(x, y, z, metadata | DECAY_BIT, 4);
    }

    /** Clears a pending decay request after the leaf has been found to be supported. */
    public static void clearDecayRequest(final World world, final int x, final int y, final int z, final int metadata) {
        world.setBlockMetadataWithNotify(x, y, z, metadata & ~DECAY_BIT, 4);
    }

    /** Drops the leaf as an item and removes it, mirroring vanilla {@code BlockLeaves.removeLeaves}. */
    public static void removeLeaf(final Block leaf, final World world, final int x, final int y, final int z,
        final int metadata) {
        leaf.dropBlockAsItem(world, x, y, z, metadata, 0);
        world.setBlockToAir(x, y, z);
    }

    /**
     * Whether the leaf at the given position can reach a block that sustains leaves by travelling through at most
     * {@code maxLeafSteps} adjacent leaf blocks. Adjacency is the six face neighbours, as in vanilla.
     */
    public static boolean hasLeafPathToSustainingBlock(final IBlockAccess world, final int x, final int y, final int z,
        final int maxLeafSteps) {
        final Queue<int[]> queue = new ArrayDeque<int[]>();
        final Set<Long> visited = new HashSet<Long>();
        queue.add(new int[] { x, y, z, 0 });
        visited.add(pack(x, y, z));
        while (!queue.isEmpty()) {
            final int[] current = queue.poll();
            final int cx = current[0];
            final int cy = current[1];
            final int cz = current[2];
            final int steps = current[3];
            for (int axis = 0; axis < 3; ++axis) {
                for (int sign = -1; sign <= 1; sign += 2) {
                    final int nx = cx + (axis == 0 ? sign : 0);
                    final int ny = cy + (axis == 1 ? sign : 0);
                    final int nz = cz + (axis == 2 ? sign : 0);
                    final Block neighbour = world.getBlock(nx, ny, nz);
                    if (neighbour.canSustainLeaves(world, nx, ny, nz)) {
                        return true;
                    }
                    if (steps < maxLeafSteps && neighbour.isLeaves(world, nx, ny, nz)
                        && visited.add(pack(nx, ny, nz))) {
                        queue.add(new int[] { nx, ny, nz, steps + 1 });
                    }
                }
            }
        }
        return false;
    }

    /**
     * Whether a {@code log} block whose low metadata bit equals {@code variantBit} lies within {@code radius}
     * Manhattan distance of the given position. Used for palm crowns, whose outer leaves are not connected to the
     * trunk by leaves.
     */
    public static boolean hasMatchingLogNearby(final IBlockAccess world, final int x, final int y, final int z,
        final int radius, final Block log, final int variantBit) {
        for (int dx = -radius; dx <= radius; ++dx) {
            for (int dy = -radius; dy <= radius; ++dy) {
                for (int dz = -radius; dz <= radius; ++dz) {
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > radius) {
                        continue;
                    }
                    final int nx = x + dx;
                    final int ny = y + dy;
                    final int nz = z + dz;
                    if (world.getBlock(nx, ny, nz) == log && (world.getBlockMetadata(nx, ny, nz) & 0x1) == variantBit) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Requests decay checks on every {@code leaf} block within {@code radius} Manhattan distance of the given
     * position, provided all chunks in the bounding box are loaded. Called when a tropical log is broken, in place
     * of the notification vanilla {@code BlockLog} sends.
     */
    public static void notifyLeavesNear(final World world, final int x, final int y, final int z, final int radius,
        final Block leaf) {
        if (!world.checkChunksExist(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius)) {
            return;
        }
        for (int dx = -radius; dx <= radius; ++dx) {
            for (int dy = -radius; dy <= radius; ++dy) {
                for (int dz = -radius; dz <= radius; ++dz) {
                    if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > radius) {
                        continue;
                    }
                    final int nx = x + dx;
                    final int ny = y + dy;
                    final int nz = z + dz;
                    if (world.getBlock(nx, ny, nz) == leaf) {
                        leaf.beginLeavesDecay(world, nx, ny, nz);
                    }
                }
            }
        }
    }

    private static long pack(final int x, final int y, final int z) {
        return ((long) (x & 0x1FFFFF) << 42) | ((long) (y & 0xFFF) << 21) | (z & 0x1FFFFF);
    }
}
