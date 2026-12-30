package dev.seakergg.frontierindustries.mechanical;
import java.util.List;
/** Shared machine ratings, pivots, and asset hierarchy for all three modules. */
public final class KineticMachineCatalog {
 private KineticMachineCatalog() {}
 public enum Module { FOUNDATION, ESSENCE, VEHICLES }
 public static final List<MachineProfile> MACHINES = List.of(
  new MachineProfile("waterwheel","Machine_Waterwheel",Module.FOUNDATION,true,96,640,0,16,256,"WheelRotor","0,0,-4","MachineRoot > Frame > WheelRotor"),
  new MachineProfile("hand_crank","Machine_Hand_Crank",Module.FOUNDATION,true,96,640,0,12,48,"CrankRotor","-10,0,0","MachineRoot > Frame > CrankRotor"),
  new MachineProfile("windmill_shaft","Machine_Windmill_Shaft",Module.FOUNDATION,true,96,640,0,10,220,"WindRotor","0,0,0","MachineRoot > Frame > WindRotor"),
  new MachineProfile("gear_housing","Machine_Gear_Housing",Module.FOUNDATION,false,64,300,5,0,0,"InputShaft","-17,0,0","MachineRoot > Frame > InputShaft"),
  new MachineProfile("mechanical_presser","Machine_Mechanical_Presser",Module.FOUNDATION,false,16,1000,120,0,0,"Flywheel","-16,9,0","MachineRoot > Frame > Flywheel"),
  new MachineProfile("conveyor_belt","Machine_Conveyor_Belt",Module.FOUNDATION,false,64,300,10,0,0,"DriveRoller","-18,-1,0","MachineRoot > Frame > DriveRoller"),
  new MachineProfile("mixer","Machine_Mixer",Module.FOUNDATION,false,64,300,8,0,0,"MixerShaft","0,12,0","MachineRoot > Frame > MixerShaft"),
  new MachineProfile("industrial_basin","Machine_Basin",Module.FOUNDATION,false,64,300,8,0,0,"BasinBody","0,-3,0","MachineRoot > Frame > BasinBody"),
  new MachineProfile("millstone","Machine_Millstone",Module.FOUNDATION,false,64,300,8,0,0,"UpperStone","0,5,0","MachineRoot > Frame > UpperStone"),
  new MachineProfile("crushing_wheels","Machine_Crushing_Wheels",Module.FOUNDATION,false,64,300,8,0,0,"LeftCrusher","-7,0,0","MachineRoot > Frame > LeftCrusher"),
  new MachineProfile("saw","Machine_Saw",Module.FOUNDATION,false,64,300,8,0,0,"SawDisk","0,3,0","MachineRoot > Frame > SawDisk"),
  new MachineProfile("drill","Machine_Drill",Module.FOUNDATION,false,64,300,8,0,0,"DrillSpindle","0,12,0","MachineRoot > Frame > DrillSpindle"),
  new MachineProfile("encased_fan","Machine_Encased_Fan",Module.FOUNDATION,false,64,300,8,0,0,"FanRotor","0,0,0","MachineRoot > Frame > FanRotor"),
  new MachineProfile("deployer_arm","Machine_Deployer_Arm",Module.FOUNDATION,false,64,300,8,0,0,"DeployPivot","0,8,0","MachineRoot > Frame > DeployPivot"),
  new MachineProfile("robot_arm","Machine_Robot_Arm",Module.FOUNDATION,false,64,300,8,0,0,"ShoulderPivot","-8,8,0","MachineRoot > Frame > ShoulderPivot"),
  new MachineProfile("fluid_pipe","Machine_Fluid_Pipe",Module.FOUNDATION,false,64,300,8,0,0,"PipeRoot","0,0,0","MachineRoot > Frame > PipeRoot"),
  new MachineProfile("pump","Machine_Pump",Module.FOUNDATION,false,64,300,8,0,0,"PumpRotor","0,0,0","MachineRoot > Frame > PumpRotor"),
  new MachineProfile("tank","Machine_Tank",Module.FOUNDATION,false,64,300,8,0,0,"TankLid","0,13,0","MachineRoot > Frame > TankLid"),
  new MachineProfile("spout","Machine_Spout",Module.FOUNDATION,false,64,300,8,0,0,"SpoutValve","0,0,0","MachineRoot > Frame > SpoutValve"),
  new MachineProfile("funnel","Machine_Funnel",Module.FOUNDATION,false,64,300,8,0,0,"FunnelGate","0,-8,0","MachineRoot > Frame > FunnelGate"),
  new MachineProfile("tunnel","Machine_Tunnel",Module.FOUNDATION,false,64,300,8,0,0,"TunnelGate","0,0,0","MachineRoot > Frame > TunnelGate"),
  new MachineProfile("crafting_grid","Machine_Crafting_Grid",Module.FOUNDATION,false,64,300,8,0,0,"GridPress","0,6,0","MachineRoot > Frame > GridPress"),
  new MachineProfile("steam_boiler","Machine_Steam_Boiler",Module.FOUNDATION,true,96,640,0,8,180,"PressureValve","0,14,0","MachineRoot > Frame > PressureValve"),
  new MachineProfile("steam_engine","Machine_Steam_Engine",Module.FOUNDATION,true,96,640,0,24,280,"PistonRod","-12,0,0","MachineRoot > Frame > PistonRod"),
  new MachineProfile("essence_grinder","Essence_Mechanical_Grinder",Module.ESSENCE,false,64,300,8,0,0,"GrindWheel","0,8,0","MachineRoot > Frame > GrindWheel"),
  new MachineProfile("flame_enchanter","Essence_Flame_Enchanter",Module.ESSENCE,false,64,300,8,0,0,"FlameCore","0,8,0","MachineRoot > Frame > FlameCore"),
  new MachineProfile("flame_forge","Essence_Flame_Forge",Module.ESSENCE,false,64,300,8,0,0,"ForgeCore","0,0,0","MachineRoot > Frame > ForgeCore"),
  new MachineProfile("printing_press","Essence_Printing_Press",Module.ESSENCE,false,64,300,8,0,0,"PrintRam","0,12,0","MachineRoot > Frame > PrintRam"),
  new MachineProfile("essence_trapdoor","Essence_Trapdoor",Module.ESSENCE,false,64,300,8,0,0,"HatchPivot","0,0,0","MachineRoot > Frame > HatchPivot"),
  new MachineProfile("essence_lantern","Essence_Lantern",Module.ESSENCE,false,64,300,8,0,0,"LanternCore","0,0,0","MachineRoot > Frame > LanternCore"),
  new MachineProfile("biplane","Vehicle_Biplane",Module.VEHICLES,true,96,640,0,42,110,"Propeller","0,0,18","MachineRoot > Frame > Propeller"),
  new MachineProfile("airship","Vehicle_Airship",Module.VEHICLES,true,96,640,0,18,420,"PropellerPair","0,8,0","MachineRoot > Frame > PropellerPair"),
  new MachineProfile("pedal_glider","Vehicle_Pedal_Glider",Module.VEHICLES,true,96,640,0,24,38,"PedalCrank","0,-4,0","MachineRoot > Frame > PedalCrank"),
  new MachineProfile("quadrotor","Vehicle_Quadrotor",Module.VEHICLES,true,96,640,0,80,95,"RotorFrontLeft","-12,5,-12","MachineRoot > Frame > RotorFrontLeft"),
  new MachineProfile("water_cargo_aircraft","Vehicle_Water_Cargo_Aircraft",Module.VEHICLES,true,96,640,0,28,360,"Propeller","0,0,20","MachineRoot > Frame > Propeller"),
  new MachineProfile("sky_freighter","Vehicle_Sky_Freighter",Module.VEHICLES,true,96,640,0,12,600,"PropellerLeft","-20,0,0","MachineRoot > Frame > PropellerLeft"),
  new MachineProfile("river_launch","Vehicle_River_Launch",Module.VEHICLES,true,96,640,0,22,180,"PropellerPivot","-24,5,0","VehicleRoot > PropellerPivot"),
  new MachineProfile("mechanical_barge","Vehicle_Mechanical_Barge",Module.VEHICLES,true,96,640,0,10,520,"DriveWheelPivot","-28,8,0","VehicleRoot > DriveWheelPivot"),
  new MachineProfile("offroad_utility","Vehicle_Offroad_Utility",Module.VEHICLES,true,96,640,0,18,240,"WheelFrontLeft","12,1,-10","VehicleRoot > WheelFrontLeft")
 );
 public static List<MachineProfile> inModule(Module module){return MACHINES.stream().filter(m->m.module()==module).toList();}
 public record MachineProfile(String id,String assetId,Module module,boolean generator,double maxRpm,double maxTorqueNm,double loadTorqueNm,double defaultRpm,double defaultTorqueNm,String pivot,String pivotCoordinates,String hierarchy){
  public KineticNetwork.NodeSpec nodeSpec(){return new KineticNetwork.NodeSpec(generator,maxRpm,maxTorqueNm,loadTorqueNm);}
 }
}
