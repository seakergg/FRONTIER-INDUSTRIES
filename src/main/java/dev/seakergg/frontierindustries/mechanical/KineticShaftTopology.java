package dev.seakergg.frontierindustries.mechanical;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;

/**
 * Server-agnostic resolver for physical shaft runs between machine ports.
 *
 * Straight shafts transmit only along their declared axis. Couplings may turn
 * the run onto another axis and can apply a fixed ratio, direction inversion,
 * and efficiency loss. This class resolves topology; world block discovery and
 * feeding the resulting links into KineticNetwork remain runtime responsibilities.
 */
public final class KineticShaftTopology {
    public static final int MAX_SHAFT_SEGMENTS = 4096;

    private static final Comparator<BlockPosition> POSITION_ORDER =
            Comparator.comparingInt(BlockPosition::x)
                    .thenComparingInt(BlockPosition::y)
                    .thenComparingInt(BlockPosition::z);

    private final Map<BlockPosition, ShaftSegment> segments = new LinkedHashMap<>();

    public synchronized void addShaft(BlockPosition position, Axis axis) {
        addSegment(position, new ShaftSegment(axis, false, 1.0, false, 0.99));
    }

    public synchronized void addCoupling(
            BlockPosition position,
            Axis inputAxis,
            double ratio,
            boolean reverse,
            double efficiency) {
        addSegment(position, new ShaftSegment(inputAxis, true, ratio, reverse, efficiency));
    }

    public synchronized void removeSegment(BlockPosition position) {
        segments.remove(Objects.requireNonNull(position, "position"));
    }

    public synchronized int segmentCount() {
        return segments.size();
    }

    public synchronized List<ShaftLink> resolve(List<MachinePort> machinePorts) {
        Objects.requireNonNull(machinePorts, "machinePorts");
        if (segments.isEmpty() || machinePorts.size() < 2) {
            return List.of();
        }

        List<MachinePort> ports = validateAndSortPorts(machinePorts);
        Map<BlockPosition, List<MachinePort>> portsByPosition = new HashMap<>();
        for (MachinePort port : ports) {
            portsByPosition.computeIfAbsent(port.position(), ignored -> new ArrayList<>()).add(port);
        }

        Map<String, ShaftLink> links = new LinkedHashMap<>();
        for (MachinePort source : ports) {
            Queue<PathState> pending = new ArrayDeque<>();
            Set<BlockPosition> visited = new HashSet<>();

            for (BlockPosition adjacent : adjacentPositions(source.position())) {
                ShaftSegment segment = segments.get(adjacent);
                if (segment != null && canConnect(source.axis(), segment,
                        adjacent.x() - source.position().x(),
                        adjacent.y() - source.position().y(),
                        adjacent.z() - source.position().z())) {
                    pending.add(PathState.start(adjacent, segment));
                }
            }

            while (!pending.isEmpty()) {
                PathState path = pending.remove();
                if (!visited.add(path.position())) {
                    continue;
                }

                for (BlockPosition adjacent : adjacentPositions(path.position())) {
                    for (MachinePort target : portsByPosition.getOrDefault(adjacent, List.of())) {
                        if (!source.id().equals(target.id())
                                && source.id().compareTo(target.id()) < 0
                                && canConnect(target.axis(), segments.get(path.position()),
                                adjacent.x() - path.position().x(),
                                adjacent.y() - path.position().y(),
                                adjacent.z() - path.position().z())) {
                            String key = source.id() + "\u0000" + target.id();
                            links.putIfAbsent(key, new ShaftLink(
                                    source.id(),
                                    target.id(),
                                    path.ratio(),
                                    path.reverse(),
                                    path.efficiency(),
                                    path.segmentCount()));
                        }
                    }

                    ShaftSegment next = segments.get(adjacent);
                    if (next == null || visited.contains(adjacent)
                            || !canTraverse(segments.get(path.position()), next,
                                    adjacent.x() - path.position().x(),
                                    adjacent.y() - path.position().y(),
                                    adjacent.z() - path.position().z())) {
                        continue;
                    }
                    PathState extended = path.extend(adjacent, next);
                    if (extended != null) {
                        pending.add(extended);
                    }
                }
            }
        }

        return links.values().stream()
                .sorted(Comparator.comparing(ShaftLink::machineA).thenComparing(ShaftLink::machineB))
                .toList();
    }

    private void addSegment(BlockPosition position, ShaftSegment segment) {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(segment, "segment");
        if (segments.size() >= MAX_SHAFT_SEGMENTS && !segments.containsKey(position)) {
            throw new IllegalStateException("Shaft topology exceeds " + MAX_SHAFT_SEGMENTS + " segments.");
        }
        if (segments.putIfAbsent(position, segment) != null) {
            throw new IllegalArgumentException("A shaft segment already occupies " + position + ".");
        }
    }

    private static List<MachinePort> validateAndSortPorts(List<MachinePort> machinePorts) {
        Set<String> ids = new HashSet<>();
        Set<BlockPosition> positions = new HashSet<>();
        List<MachinePort> sorted = new ArrayList<>(machinePorts.size());
        for (MachinePort port : machinePorts) {
            Objects.requireNonNull(port, "machine port");
            if (!ids.add(port.id())) {
                throw new IllegalArgumentException("Duplicate machine port ID: " + port.id());
            }
            if (!positions.add(port.position())) {
                throw new IllegalArgumentException("Multiple machine ports occupy " + port.position() + ".");
            }
            sorted.add(port);
        }
        sorted.sort(Comparator.comparing(MachinePort::id));
        return List.copyOf(sorted);
    }

    private static boolean canConnect(
            Axis portAxis, ShaftSegment segment, int dx, int dy, int dz) {
        return segment != null
                && aligned(portAxis, dx, dy, dz)
                && (segment.coupling() || segment.axis() == portAxis);
    }

    private static boolean canTraverse(
            ShaftSegment current, ShaftSegment next, int dx, int dy, int dz) {
        return (current.coupling() || aligned(current.axis(), dx, dy, dz))
                && (next.coupling() || aligned(next.axis(), dx, dy, dz));
    }

    private static boolean aligned(Axis axis, int dx, int dy, int dz) {
        return switch (axis) {
            case X -> dx != 0 && dy == 0 && dz == 0;
            case Y -> dx == 0 && dy != 0 && dz == 0;
            case Z -> dx == 0 && dy == 0 && dz != 0;
        };
    }

    private static List<BlockPosition> adjacentPositions(BlockPosition position) {
        List<BlockPosition> adjacent = new ArrayList<>(6);
        for (Axis axis : Axis.values()) {
            adjacent.add(position.offset(axis.dx(), axis.dy(), axis.dz()));
            adjacent.add(position.offset(-axis.dx(), -axis.dy(), -axis.dz()));
        }
        adjacent.sort(POSITION_ORDER);
        return adjacent;
    }

    public enum Axis {
        X(1, 0, 0),
        Y(0, 1, 0),
        Z(0, 0, 1);

        private final int dx;
        private final int dy;
        private final int dz;

        Axis(int dx, int dy, int dz) {
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
        }

        public int dx() { return dx; }
        public int dy() { return dy; }
        public int dz() { return dz; }
    }

    public record BlockPosition(int x, int y, int z) {
        public BlockPosition offset(int dx, int dy, int dz) {
            return new BlockPosition(x + dx, y + dy, z + dz);
        }
    }

    public record MachinePort(String id, BlockPosition position, Axis axis) {
        public MachinePort {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(position, "position");
            Objects.requireNonNull(axis, "axis");
            id = id.trim();
            if (id.isEmpty()) {
                throw new IllegalArgumentException("Machine port ID cannot be blank.");
            }
        }
    }

    public record ShaftLink(
            String machineA,
            String machineB,
            double ratio,
            boolean reverse,
            double efficiency,
            int segmentCount) {
    }

    private record ShaftSegment(
            Axis axis,
            boolean coupling,
            double ratio,
            boolean reverse,
            double efficiency) {
        private ShaftSegment {
            Objects.requireNonNull(axis, "axis");
            if (!Double.isFinite(ratio) || ratio <= 0.0 || ratio > 16.0) {
                throw new IllegalArgumentException("Shaft ratio must be finite and in (0, 16].");
            }
            if (!Double.isFinite(efficiency) || efficiency <= 0.0 || efficiency > 1.0) {
                throw new IllegalArgumentException("Shaft efficiency must be finite and in (0, 1].");
            }
            if (!coupling && (Math.abs(ratio - 1.0) > 1.0e-9 || reverse)) {
                throw new IllegalArgumentException("Straight shafts cannot change ratio or direction.");
            }
        }
    }

    private record PathState(
            BlockPosition position,
            double ratio,
            boolean reverse,
            double efficiency,
            int segmentCount) {
        private static PathState start(BlockPosition position, ShaftSegment segment) {
            return new PathState(
                    position, segment.ratio(), segment.reverse(), segment.efficiency(), 1);
        }

        private PathState extend(BlockPosition nextPosition, ShaftSegment segment) {
            double nextRatio = ratio * segment.ratio();
            double nextEfficiency = efficiency * segment.efficiency();
            if (!Double.isFinite(nextRatio) || nextRatio > 16.0
                    || !Double.isFinite(nextEfficiency) || nextEfficiency <= 0.0) {
                return null;
            }
            return new PathState(
                    nextPosition,
                    nextRatio,
                    reverse ^ segment.reverse(),
                    nextEfficiency,
                    segmentCount + 1);
        }
    }
}
