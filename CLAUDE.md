# Robot arm (Lynxmotion AL5D)

Java software controlling and simulating a Lynxmotion AL5D arm with an SSC-32 board.
New findings about the arm, its geometry and the tooling are recorded in this file.

## Build and run

- Java 21, plain `javac`, no build tool: `./run.sh [main class] [args]` (rebuilds `build/classes`, passes `$JAVA_OPTS`).
- Serial port via jSerialComm, 115200 baud. Channels: 0 base, 1 humerus, 2 ulna, 3 hand, 4 gripper, 5 wrist rotate.
- `ArmServer` keeps the serial port open and takes commands on localhost:7654; send them with
  `tools/arm.sh "move x y z aa rot [t]" "grip mm" "park" "quit"`.
- `tools/camera.sh <camera name pattern> [file]` writes the current camera frame about 5 times per second.
- Simulator (Java3D): `SimScene x,y,top,front,right[,yaw] ...` shows the parked arm with the given dice.

## Coordinates

- x forward, y left, z up; origin is the base centre, z=0 is the board surface (table 20 mm lower).
- `aa` is the angle of attack of the hand (90 = pointing down), `rot` the wrist rotation.
- Board: front edge x=145.5, left edge y=93.5, right edge y=-100.5; cubes are 20 mm.
- `CollisionCheck` rejects z below `-Drobot.minZ` (default -10; table level needs -25).

## Geometry

Values in `GeometryAL5D`: humerus 146.05 mm, ulna 187.325 mm, hand 103 mm, base height 70 mm.

- **Ulna length is confirmed.** Measured between the two servo screw heads: 186 mm.
  Lynxmotion states 7.375" (187.3 mm), see `docs/PLTW-AL5D-Guide-11.pdf` (no dimensioned drawing in it).
  A third-party model (Robotics Toolbox, `al5d_robot.urdf`) uses 177.5 mm; that does not match this arm.
- **The silver tube is not parallel to the line between the elbow and wrist axes.**
  The tube sits between a large bracket (elbow) and a standard bracket (wrist), so the two axes
  are at different distances from the tube axis.
  - Estimate from a side photo: elbow axis about 14 mm, wrist axis about 5 mm below the tube axis,
    which gives about 2.7 degrees (uncertain, 2 to 4 degrees).
  - The Robotics Toolbox model rotates the forearm mesh by 0.0427 rad (2.45 degrees) against the
    axis line, and the hand mesh by the complement. That the mesh follows the tube is an inference.
  - A direct measurement is not possible: axes and tube lie in different planes.
- **Why it matters.** The inverse kinematics only knows the axis line, but the calibration poses
  set "tube horizontal" as ulna angle 0. With the tube horizontal the axis line rises towards the
  wrist by about 8 mm. Uncorrected, the wrist is about 8 mm off the computed point, perpendicular
  to the forearm on the tube side (on the board about 7 mm too high and 4 mm too far out).
  The hand angle is not affected, because the hand was calibrated in the same poses.
- **Correction (2026-12-21, not yet checked on the real arm).** `GeometryAL5D.ULNA_TUBE_ANGLE = 2.5`;
  `PhysicalMapper` subtracts it from the ulna angle and adds it to the hand angle, `toAngles` does
  the reverse. Inverse kinematics and simulator are unchanged (they use the axis line).
  Calibration poses (`JogUI`, `CalibrationPose`) are given relative to the tube.
  To check on the arm: at the same coordinates the gripper must now be lower than before, not higher.
- The grip points in `CubeTower` were converted by calculation so that the servo values stay the
  same (checked: within 1 pulse unit, points above the towers within 4); they are to be taught again.
- The code from 2015 never contained this offset; it only appears in the original paper sketch
  of the kinematics (`docs/Skizze2015_EbeneXZ.jpg`).
- Photos taken with a phone carry the location in their metadata; remove it before committing.
- Further deviations seen on the real arm: it sags at long reach (up to about 15 mm at 220 mm),
  and positions near the board corners were 10 to 18 mm off the model.

## Working with the real arm

- Make sure the board is ready before a run that moves the arm; stop when a hand is in the camera image.
- Model coordinates are not real coordinates: check with a camera image before closing or opening the gripper.
- Both jaws must be visible in the image before lowering; turn the wrist by 90 degrees if one is hidden.
  Changing `rot` by 90 degrees shifts the jaws by about 2 cm, so check the position again afterwards.
- Shadows show the height: the offset between a jaw tip and its shadow vanishes at contact.
- When the gripper rests on a cube, do not move sideways; lift first.
- Take an image after closing and after lifting: a grip on only half of the cube slips when lifted.
- Report a placement as done only after measuring both edge distances in an image.
- A steep camera view from the front and above works; a flat view cannot resolve depth.
- The dice exist in two mirrored variants (faces 3 and 4 swapped).

## Repository

- The repository is public. `Robotfotos/` is ignored; do not commit photos or personal names.
- Do not commit the `.project` files (they are changed by the IDE).
- Delete snapshot and camera image folders after evaluating them.
