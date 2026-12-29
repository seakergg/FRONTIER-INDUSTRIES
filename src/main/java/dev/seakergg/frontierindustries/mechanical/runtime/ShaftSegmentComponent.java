package dev.seakergg.frontierindustries.mechanical.runtime;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import javax.annotation.Nullable;

/** Persisted physical transmission metadata for a placed shaft or coupling block. */
public final class ShaftSegmentComponent implements Component<ChunkStore> {
    public static final String COMPONENT_ID = "FrontierShaftSegment";

    public static final BuilderCodec<ShaftSegmentComponent> CODEC =
            BuilderCodec.builder(ShaftSegmentComponent.class, ShaftSegmentComponent::new)
                    .append(new KeyedCodec<>("Kind", Codec.STRING),
                            (state, value) -> state.kind = value,
                            state -> state.kind).add()
                    .append(new KeyedCodec<>("Axis", Codec.STRING),
                            (state, value) -> state.axis = value,
                            state -> state.axis).add()
                    .append(new KeyedCodec<>("Ratio", Codec.DOUBLE),
                            (state, value) -> state.ratio = value,
                            state -> state.ratio).add()
                    .append(new KeyedCodec<>("Reverse", Codec.BOOLEAN),
                            (state, value) -> state.reverse = value,
                            state -> state.reverse).add()
                    .append(new KeyedCodec<>("Efficiency", Codec.DOUBLE),
                            (state, value) -> state.efficiency = value,
                            state -> state.efficiency).add()
                    .build();

    private String kind = "shaft";
    private String axis = "X";
    private double ratio = 1.0;
    private boolean reverse;
    private double efficiency = 0.99;

    public ShaftSegmentComponent() {
    }

    private ShaftSegmentComponent(ShaftSegmentComponent source) {
        kind = source.kind;
        axis = source.axis;
        ratio = source.ratio;
        reverse = source.reverse;
        efficiency = source.efficiency;
    }

    public static ShaftSegmentComponent shaft(String axis) {
        ShaftSegmentComponent component = new ShaftSegmentComponent();
        component.kind = "shaft";
        component.axis = requireAxis(axis);
        return component;
    }

    public static ShaftSegmentComponent coupling() {
        ShaftSegmentComponent component = new ShaftSegmentComponent();
        component.kind = "coupling";
        component.axis = "X";
        component.ratio = 1.0;
        component.efficiency = 0.97;
        return component;
    }

    public boolean isValid() {
        return ("shaft".equals(kind) || "coupling".equals(kind))
                && isAxis(axis)
                && Double.isFinite(ratio) && ratio > 0.0 && ratio <= 16.0
                && Double.isFinite(efficiency) && efficiency > 0.0 && efficiency <= 1.0
                && ("coupling".equals(kind) || (ratio == 1.0 && !reverse));
    }

    private static String requireAxis(String value) {
        if (!isAxis(value)) {
            throw new IllegalArgumentException("Shaft axis must be X, Y, or Z.");
        }
        return value;
    }

    private static boolean isAxis(String value) {
        return "X".equals(value) || "Y".equals(value) || "Z".equals(value);
    }

    public String getKind() { return kind; }
    public boolean isCoupling() { return "coupling".equals(kind); }
    public String getAxis() { return axis; }
    public double getRatio() { return ratio; }
    public boolean isReverse() { return reverse; }
    public double getEfficiency() { return efficiency; }

    @Nullable
    @Override
    public Component<ChunkStore> clone() {
        return new ShaftSegmentComponent(this);
    }
}
