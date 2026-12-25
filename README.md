# Thaumic Horizons Legacy

An unofficial port of [Thaumic Horizons](https://github.com/GTNewHorizons/ThaumicHorizons), Kentington's addon for Thaumcraft 4, to
Minecraft 1.20.1 (Forge), as an addon to Thaumic Legacy: a vat that heals, grows and changes living things, souls in jars, blood
alchemy, lenses and wand foci, vortices and the pocket planes behind them, golems made of blocks.

To play it one needs Thaumic Legacy and Curios. JEI, Jade and Epic Fight are optional: JEI shows what is made in the vat, by the
soul machines and in a vortex, Jade what machines and creatures are up to.

## Building

1. Java 17.
2. Put two jars into `libs/`: the Thaumic Legacy jar named in `gradle.properties` (`tl_version`,
   `thaumiclegacy-1.20.1-<tl_version>.jar`) and the Forge jar of Jade 11.11.1 as `jade-11.11.1.jar` (`jade_version`).
   Everything else is downloaded.
3. `./gradlew build`; the jar is in `build/libs/`.

To run the game from the project (`./gradlew runClient`), also put your own `Thaumcraft-1.7.10-4.2.3.5.jar` into `libs/`: Thaumic
Legacy reads its textures and sounds from it. Nothing of Thaumcraft is in this repository or in the jar.

## Licence

GNU Lesser General Public License 3.0 or later, as the original. See LICENSE (the LGPL), COPYING (the GPL it refers to) and NOTICE.md.

## Credits

- **Kentington** made Thaumic Horizons.
- The **GregTech: New Horizons** team continues it for Minecraft 1.7.10 with Kentington's permission; this port is based on that version.
- **Azanor** made Thaumcraft, which it was all built upon.

This port is not affiliated with or endorsed by any of them.

## The author's request

Kentington gave the continuation of the mod a blessing and asked for one thing: that it never be used to promote a political or
ideological agenda. It is a request and not a term of the licence. Please honour it.
