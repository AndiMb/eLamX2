# eLamX
eLamX is an OpenSource, Java-written composite calculator, which is being developed at [Technische Universität Dresden](https://tu-dresden.de), [Institute of Aerospace Engineering](https://tu-dresden.de/ing/mw/ilr), [Chair of Aircraft Engineering](https://tu-dresden.de/ing/mw/ilr/lft). Calculations are based on the classical laminated plate theory. The program is based on the [Netbeans Platform](https://netbeans.apache.org/) and uses the [View3DSuite](https://github.com/AndiMb/View3DSuite).

<p align="center">
<img src="Resource/eLamX_Hauptfenster.png"
  alt="Screenshot of eLamX² version 3.2"
  width="686">
</p>

## Downloading eLamX

You can download the latest release [here](https://github.com/AndiMb/eLamX2/releases).

## What eLamX² calculates

- **Laminate:** ABD matrix, engineering constants, stresses, strains and reserve factors of each layer with two failure criteria at their own load levels, interlaminar shear from transverse forces, last ply failure
- **Plates:** buckling, natural frequencies and deflection with stiffeners and cutouts, sandwich structures with finite elements
- **Holes and joints:** stresses around holes, notched strength (Whitney/Nuismer), bolted joints, bonded joints
- **Beams and tubes:** thin-walled profiles with column and local buckling, pressure vessels, tubes under axial force, bending, torsion and pressure with buckling
- **Manufacturing:** spring-in and corner unfolding, draping, ply thickness from the fibre areal weight
- **Materials:** micromechanics, material database, A- and B-basis values of test series
- **Optimization** of the stacking sequence, batch mode and export to finite element programs

The [wiki](https://github.com/AndiMb/eLamX2/wiki) explains the theory and the limits of each calculation. The folder `Example_Files` contains a project for many of them:

| File | Content |
|---|---|
| `strengthexample1.elamx` | two failure criteria, interlaminar shear, corner unfolding |
| `notchexample1.elamx` | notched strength |
| `boltedjointexample1.elamx`, `bondedjointexample1.elamx` | joints |
| `profileexample1.elamx` | I section and hat section |
| `tubeexample1.elamx` | tubes under axial force, bending, torsion and external pressure |
| `couponexample1.elamx` | basis values of test series, ply thickness |
| `sandwichexample1.elamx` | compressed sandwich plate and four-point bending test |

eLamX² up to 3.3 cannot open projects with a second failure criterion, a load level, transverse forces, notched strength, corner unfolding, joints, profiles, tubes with more loads or the constraint "Tube with buckling". It would evaluate them incorrectly or delete these inputs on saving. Such files have `version="2"` in the element `<elamx>`, all others `version="1"`. The class `FileVersion` decides this.

## eLamX Web

[eLamX Web](https://andimb.github.io/eLamX/) is a separate program, rewritten from scratch. It runs in the browser without installation, also on a phone. It reads and writes the same project files (`.elamx`), which stay on your device. The source code and a desktop version are in the [GitHub project](https://github.com/AndiMb/eLamX).

## Coding eLamX

1. get and openJDK build, e.g. from https://adoptium.net/de/temurin/releases/
2. Unpack/install JDK
3. get Apache Netbeans from https://netbeans.apache.org/download
4. unpack/install Apache Netbeans
5. Open Apache Netbeans
6. clone eLamX2 https://github.com/AndiMb/eLamX2
7. Init GIT submodule View3DSuite by running "git submodule update --init --recursive" in the eLamX² clone directory

### Finite element kernel for sandwich structures

The module `Sandwich` calls a finite element kernel written in Rust (`Sandwich/kernel`). The build compiles it for your machine if [Rust](https://rustup.rs) is installed, on Windows together with the C++ build tools of Visual Studio. Without Rust eLamX² builds and runs as well, only the calculation of sandwich structures reports that the kernel is missing.

- `cargo test --release` in `Sandwich/kernel` compares the kernel with analytical solutions.
- The CI builds the kernel for Windows, Linux and macOS and passes `-Dkernel.prebuilt=true`, so that Ant uses these files from `Sandwich/release/modules/lib`.
- `Example_Files/sandwichexample1.elamx` contains a compressed plate and a four-point bending test.

### Reference values for the buckling of tubes

`TubeReferenceTest` compares the buckling loads of tubes with `tubes.csv`. These 30 cases, 20 of them random, come from `ring_elements.py` in `Classical_Laminated_Plate_Theory_PressureVessel/test/ringelements`, an independent calculation with ring elements. The script needs Python with NumPy and SciPy and runs for about two minutes. The build does not need it.

### Conventions

- The ID of an action is the full name of its class.
- Failure criteria and micromechanical models are registered in the `layer.xml` of their module, because their names and defaults are set there. Everything else uses `@ServiceProvider`.
- The names of classes stored in project files must not change without an alias, see `SavedClass`.
- `AutoUpdate-Show-In-Client` is set by the build and does not belong in `manifest.mf`.

## Documentation

A documentation of the theory and usage of eLamX² can be found in the [wiki](https://github.com/AndiMb/eLamX2/wiki).

### Updates

The update center of eLamX² loads its packages from the latest GitHub release. The CI builds them with `ant update-center` for every tag `v*`. The catalog with the address and the SHA-512 checksum of each package is attached to the release itself, the packages (one NBM file per module) to the pre-release `updates-<version>`, so that they do not hide the downloads. eLamX² does not install a package that does not match its checksum.

- A module is only offered as an update if its `OpenIDE-Module-Specification-Version` was raised.
- A new module only arrives with an update if a module that is already installed depends on it. That is why `WelcomeScreen` depends on `CouponTests_UI`, `Draping_UI`, `Joints_UI`, `Profile_UI` and `Sandwich_UI`; add further new modules there.
- If a module uses something new in another module, raise the `specification-version` of that dependency in `nbproject/project.xml`. Otherwise eLamX² may combine an updated module with an old one.
- All outputs name the version of the module `Core`, so raise it with every release. The branding belongs to no module and keeps its old state after an update; only the title of the splash screen window still shows it.
- If the installation folder is write-protected, updates go to the user folder and stay there when a newer version is installed. eLamX² then loads the newer JAR of each module, but `InstalledFileLocator` prefers the user folder. Look for native libraries next to the module, therefore, as `NativeKernel` does.
- Updates replace the modules of eLamX², but neither the Java runtime nor the NetBeans Platform. When the platform changes, change `updates.catalog` in `nbproject/project.properties` and the address in `Core/src/de/elamx/core/Bundle.properties`, so that older installations are not offered modules that do not fit.
