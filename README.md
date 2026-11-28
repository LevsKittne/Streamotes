![mod preview](https://cdn.modrinth.com/data/IAJz3K09/images/14fd21113e4596aeb17e7edf8c73e8c17c8c930c.webp)

# ![mod icon](https://cdn.modrinth.com/data/IAJz3K09/7851ef5421502493713523b2cb5bc3e82f047842.webp) Streamotes

All mod information and download links can be found on the [Modrinth mod page](https://modrinth.com/mod/streamotes).

## Oxean

This GitHub fork keeps the upstream Streamotes project by XspeedPL. The `oxean` branch contains two Oxean components:

- `paper/` contains the server plugin used by Oxean. It adds the `/streamotes emojis` menu and resends the client configuration after joining through a proxy.
- `oxean-addon/` contains the Fabric add-on. It positions zero-width 7TV layers over the preceding emote and supports the optional Oxean emote pack.

For Minecraft Java 26.3, install Fabric Loader 0.19.5 or later, Fabric API, and [Streamotes 1.2.16 for Fabric](https://modrinth.com/plugin/streamotes/version/dpqTOihw). Put the JAR from [Oxean Streamotes Releases](https://github.com/LevsKittne/Streamotes/releases/latest) in the same `mods` folder. For example, `BANGER RaveTime wideRAVE` draws both overlays on `BANGER`.

To build the server plugin, run `./gradlew :paper:build` with JDK 25. To build the add-on, run `bash oxean-addon/build-release.sh` with JDK 25. The script checks each downloaded compile dependency against its pinned SHA-256.

GitHub Actions builds and attests the add-on when an `oxean-addon-v<version>` tag is pushed. To verify a downloaded release, run `gh attestation verify oxean-streamotes-1.1.1.jar -R LevsKittne/Streamotes` with the filename you downloaded.
