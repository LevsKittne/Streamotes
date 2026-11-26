![mod preview](https://cdn.modrinth.com/data/IAJz3K09/images/14fd21113e4596aeb17e7edf8c73e8c17c8c930c.webp)

# ![mod icon](https://cdn.modrinth.com/data/IAJz3K09/7851ef5421502493713523b2cb5bc3e82f047842.webp) Streamotes

All mod information and download links can be found on the [Modrinth mod page](https://modrinth.com/mod/streamotes).

## Oxean

This GitHub fork keeps the upstream Streamotes project by XspeedPL. The `oxean` branch contains two Oxean components:

- `paper/` contains the server plugin used by Oxean. It adds the `/streamotes emojis` menu and resends the client configuration after joining through a proxy.
- `oxean-addon/` contains the Fabric add-on. It positions zero-width 7TV layers over the preceding emote and supports the optional Oxean emote pack.

For Minecraft Java 26.3, install Fabric Loader 0.19.5 or later, Fabric API, and [Streamotes 1.2.16 for Fabric](https://modrinth.com/plugin/streamotes/version/dpqTOihw). Put the [Oxean add-on](https://oxean.fun/mods/oxean-streamotes-1.1.0.jar) in the same `mods` folder. For example, `BANGER RaveTime wideRAVE` draws both overlays on `BANGER`.

To build the server plugin, run `./gradlew :paper:build` with JDK 25. To build the add-on, set `OXEAN_CLIENT_CLASSPATH` to the Minecraft 26.3 client JAR, the original Streamotes 1.2.16 JAR, Fabric Loader and the required Fabric API modules, Mixin, and their compile dependencies. Run `bash oxean-addon/build.sh` with JDK 25. Use the path separator expected by that JDK.
