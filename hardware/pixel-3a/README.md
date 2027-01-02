# Pixel 3a desk enclosure · closed rim beta

![CAD assembly](../../docs/images/assembly.jpg)

This prototype is for a **bare Pixel 3a** in landscape, USB-C to the right, buttons up. Its projected footprint is 174 × 70.3 mm and it stands 90 mm tall. The screen leans back 12°. The rear shell vents and the opening for the angled USB-C cable must remain clear. During the fit test, check that the front frame leaves the ambient light sensor exposed. With automatic brightness on, cover and uncover the sensor for five seconds and compare the clock’s response with the bare phone.

First print the [phone fit frame](3MF/00-Fit.3mf) or open its [A1 mini project](Bambu/DotDock-00-Fit-A1-mini-PLA.3mf). The 151.8 × 70.6 mm seat allows 0.25 mm on each side. A bare Pixel 3a had a little play and the buttons stayed free. Check your phone without a cable, screen down, on a clean flat surface. The 52 mm pocket sits inside the closed top edge. Remove the frame to use the power and volume buttons.

Then print [the 46 mm USB sample](3MF/00-Provino-USB.3mf). Both pieces are cut straight from the complete front and back. Check the phone edge, the connector, the cable pass-through and both guides without forcing anything. The straight guides have a 0.20 mm allowance per side and no latch. Hold both halves when lifting. Secure the joint temporarily while testing. The connector shape and phone details are approximate. The full closed frame still needs a physical test. The original back fits the new frame in CAD. There are no magnets in this beta. Check the fit and stability of your print before use.

- [Front](3MF/01-Frontale.3mf) and [rear](3MF/02-Retro.3mf) are separate plates in millimetres. They are oriented with the exterior surface down. Use the same material for the sample and final print. On a 180 mm bed, check the 3 mm side margins before slicing.
- [STL](STL) contains alternatives to the geometry-only 3MF plates.
- [FreeCAD document](CAD/DotDock.FCStd) includes reference bodies for the phone and connectors. [STEP](CAD/DotDock.step) contains just the enclosure. The [FreeCAD macro](CAD/DotDock.FCMacro) regenerates the CAD and meshes. To rebuild the plates, put the new meshes in STL and run `python3 plates.py` from this folder.
- [Istruzioni illustrate di montaggio](montaggio.html) are in Italian. Open the downloaded file locally.

## Bambu Studio projects

Open each file as a project and review the settings before slicing. All three projects target a **Bambu Lab A1 mini** with a 0.4 mm nozzle, textured PEI plate and 0.20 mm layers. Brim and supports are off.

| Project | Filament | Nozzle | Bed | Wall loops |
| --- | --- | --- | --- | --- |
| [Fit frame](Bambu/DotDock-00-Fit-A1-mini-PLA.3mf) | SUNLU PLA Matte | 215 °C | 60 °C | 3 |
| [Front](Bambu/DotDock-01-Frontale-A1-mini-PLA.3mf) | SUNLU PLA Matte | 215 °C | 60 °C | 3 |
| [Rear](Bambu/DotDock-02-Retro-A1-mini-PETG.3mf) | ELEGOO Rapid PETG Grey | 245 °C | 75 °C | 4 |

The rear project includes the DotDock symbol on the right side. The 14 mm D is recessed by 0.45 mm. Its 6 mm dot stays flush with the side wall. The logo uses the same filament as the shell. The desktop CAD and geometry-only files include the same mark. Choose **Plain** in the designer or set `withLogo=False` in the macro for a smooth side.

![Cable exit](../../docs/images/rear.jpg)

## Licensing

The DotDock enclosure and fit sample by **Maurizio Mangione AKA Granze** (2027) are available under [Creative Commons Attribution 4.0 International](https://creativecommons.org/licenses/by/4.0/). The license covers the geometry and the FCStd, STEP, STL and 3MF model files. See the [complete terms](CC-BY-4.0.txt).

When sharing a model, credit the author, link to the source and license, and indicate any changes. For an unchanged copy you can use the following credit.

> [DotDock Pixel 3a enclosure](https://github.com/Granze/DotDock) © 2027 Maurizio Mangione AKA Granze, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Unmodified.

The FreeCAD macro, Python script and documentation use the [MIT License](../../LICENSE). The [DotDock logo](../../brand/NOTICE.txt) is reserved, including the relief on the Bambu Studio plate.
