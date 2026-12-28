package dev.seakergg.frontierindustries.mechanical;

import java.util.List;

/** Shared machine ratings and exact model-space pivot references (32 units = 1 block). */
public final class KineticMachineCatalog {
    private KineticMachineCatalog() {}

    public static final List<MachineProfile> MACHINES = List.of(
            new MachineProfile("waterwheel", "Machine_Waterwheel", true, 24, 320, 0, 16, 256,
                    "WheelRotor", "0, 0, -4", "MachineRoot > {LeftSupport, RightSupport, Axle, WheelRotor > Hub/Spokes[4]/Paddles[8]}"),
            new MachineProfile("gear_housing", "Machine_Gear_Housing", false, 64, 300, 5, 2.0, 0.95,
                    "InputShaft; OutputShaft", "-17, 0, 0; 17, 0, 0", "MachineRoot > Housing > {InputShaft > InputGear, OutputShaft > OutputGear}"),
            new MachineProfile("mechanical_presser", "Machine_Mechanical_Presser", false, 16, 1000, 120, 0.25, 0.90,
                    "Flywheel; RamSlider", "-16, 9, 0; 0, 4, 0", "MachineRoot > PressFrame > {Flywheel > CrankArm, RamSlider > PressHead}"),
            new MachineProfile("conveyor_belt", "Machine_Conveyor_Belt", false, 64, 300, 10, 1.0, 0.95,
                    "DriveRoller; ReturnRoller", "-18, -1, 0; 18, -1, 0", "MachineRoot > ConveyorFrame > {DriveRoller, ReturnRoller, BeltLoopTop, BeltLoopReturn}")
    );

    public record MachineProfile(String id, String assetId, boolean generator,
                                 double maxRpm, double maxTorqueNm, double loadTorqueNm,
                                 double defaultRatio, double efficiency, String pivots,
                                 String pivotCoordinates, String hierarchy) {
        public KineticNetwork.NodeSpec nodeSpec() {
            return new KineticNetwork.NodeSpec(generator, maxRpm, maxTorqueNm, loadTorqueNm);
        }
    }
}
