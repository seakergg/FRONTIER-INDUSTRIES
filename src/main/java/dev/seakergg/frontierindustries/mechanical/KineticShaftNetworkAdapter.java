package dev.seakergg.frontierindustries.mechanical;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.TreeSet;

/**
 * Converts undirected, resolved physical shaft paths into directed kinetic
 * connections rooted at active generators.
 *
 * The topology resolver stores each link from the lexicographically smaller
 * machine ID to the larger one. This adapter reverses the ratio when power
 * must travel in the opposite direction and preserves direction inversion.
 */
public final class KineticShaftNetworkAdapter {
    private static final Comparator<Edge> EDGE_ORDER =
            Comparator.comparing(Edge::targetId);

    private KineticShaftNetworkAdapter() {
    }

    /**
     * Adds a deterministic spanning forest to an already registered network.
     * Each reachable non-generator receives at most one driver. Generator
     * nodes are never driven by another generator or by a downstream branch.
     *
     * @return the number of directed kinetic connections added
     */
    public static int connectFromGenerators(
            KineticNetwork network,
            List<KineticShaftTopology.ShaftLink> links,
            Set<String> activeGeneratorIds) {
        return connectFromGenerators(network, links, activeGeneratorIds, Map.of());
    }

    /**
     * Adds machine-internal transmission profiles when power enters a machine node.
     * Profiles are keyed by the target machine node ID, so a shaft's own ratio and
     * efficiency remain independent from the machine's internal transmission.
     */
    public static int connectFromGenerators(
            KineticNetwork network,
            List<KineticShaftTopology.ShaftLink> links,
            Set<String> activeGeneratorIds,
            Map<String, TransmissionProfile> targetProfiles) {
        Objects.requireNonNull(network, "network");
        Objects.requireNonNull(targetProfiles, "targetProfiles");
        Objects.requireNonNull(links, "links");
        Objects.requireNonNull(activeGeneratorIds, "activeGeneratorIds");

        if (links.isEmpty() || activeGeneratorIds.isEmpty()) {
            return 0;
        }

        Set<String> generators = new TreeSet<>();
        for (String id : activeGeneratorIds) {
            generators.add(requireId(id));
        }

        Map<String, List<Edge>> adjacency = new HashMap<>();
        for (KineticShaftTopology.ShaftLink link : links) {
            Objects.requireNonNull(link, "shaft link");
            String a = requireId(link.machineA());
            String b = requireId(link.machineB());
            if (a.equals(b)) {
                throw new IllegalArgumentException("A shaft link cannot connect a machine to itself.");
            }
            validateTransmission(link.ratio(), link.efficiency());
            adjacency.computeIfAbsent(a, ignored -> new ArrayList<>())
                    .add(new Edge(b, link.ratio(), link.reverse(), link.efficiency()));
            adjacency.computeIfAbsent(b, ignored -> new ArrayList<>())
                    .add(new Edge(a, 1.0 / link.ratio(), link.reverse(), link.efficiency()));
        }
        adjacency.values().forEach(edges -> edges.sort(EDGE_ORDER));

        Set<String> claimed = new HashSet<>(generators);
        int connections = 0;
        for (String root : generators) {
            Queue<String> pending = new ArrayDeque<>();
            pending.add(root);
            while (!pending.isEmpty()) {
                String current = pending.remove();
                for (Edge edge : adjacency.getOrDefault(current, List.of())) {
                    if (claimed.contains(edge.targetId())) {
                        continue;
                    }
                    if (edge.ratio() > 16.0 || !Double.isFinite(edge.ratio())) {
                        throw new IllegalArgumentException(
                                "Reverse shaft ratio exceeds the kinetic runtime limit for "
                                        + current + " -> " + edge.targetId());
                    }
                    TransmissionProfile profile = targetProfiles.getOrDefault(
                            edge.targetId(), TransmissionProfile.IDENTITY);
                    double effectiveRatio = edge.ratio() * profile.ratio();
                    double effectiveEfficiency = edge.efficiency() * profile.efficiency();
                    if (!Double.isFinite(effectiveRatio) || effectiveRatio <= 0.0
                            || effectiveRatio > 16.0
                            || !Double.isFinite(effectiveEfficiency)
                            || effectiveEfficiency <= 0.0 || effectiveEfficiency > 1.0) {
                        throw new IllegalArgumentException(
                                "Combined shaft and machine transmission is outside runtime limits for "
                                        + current + " -> " + edge.targetId());
                    }
                    network.connect(
                            current,
                            edge.targetId(),
                            effectiveRatio,
                            edge.reverse() ^ profile.reverse(),
                            effectiveEfficiency);
                    claimed.add(edge.targetId());
                    pending.add(edge.targetId());
                    connections++;
                }
            }
        }
        return connections;
    }

    private static void validateTransmission(double ratio, double efficiency) {
        if (!Double.isFinite(ratio) || ratio <= 0.0 || ratio > 16.0) {
            throw new IllegalArgumentException("Shaft ratio must be finite and in (0, 16].");
        }
        if (!Double.isFinite(efficiency) || efficiency <= 0.0 || efficiency > 1.0) {
            throw new IllegalArgumentException("Shaft efficiency must be finite and in (0, 1].");
        }
        double reverseRatio = 1.0 / ratio;
        if (!Double.isFinite(reverseRatio)) {
            throw new IllegalArgumentException("Shaft ratio cannot be inverted safely.");
        }
    }

    private static String requireId(String id) {
        Objects.requireNonNull(id, "machine ID");
        String value = id.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Machine ID cannot be blank.");
        }
        return value;
    }

    public record TransmissionProfile(double ratio, boolean reverse, double efficiency) {
        private static final TransmissionProfile IDENTITY = new TransmissionProfile(1.0, false, 1.0);

        public TransmissionProfile {
            validateTransmission(ratio, efficiency);
        }
    }

    private record Edge(String targetId, double ratio, boolean reverse, double efficiency) {
    }
}
