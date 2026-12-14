# Camelopard Updater

Camelopard Updater is a Forge 1.7.10 coremod that installs or updates a mod from a configured GitHub repository. This installation occurs before Forge scans the instance's `mods` folder. This is an alpha release.

## Installation and configuration

1. Put the Camelopard Updater JAR in the `mods/` folder of a Forge 1.7.10 instance.
2. Launch once to create `config/camelopardupdater.cfg`. The mod has no behavior by default.
3. Open the configuration file at `config/camelopardupdater.cfg`, and set `enabled` to `true`, and enter the GitHub repository in `owner/repo` form.
4. Relaunch Minecraft. Camelopard Updater will check the GitHub repository for the latest release, compare it to the local downloaded copy, and update the mod if there is a new version available.

```text
settings {
    B:enabled=true
    S:githubRepository=owner/repo
}
```

## How updates work

Currently, the updater checks GitHub's latest release and finds the forge mod JAR. It skips the download if `mods/` already contains an up-to-date mod version.

After downloading, it deletes the old version of the mod based on `modid`, then installs the downloaded JAR.

## Build from source

First, clone the repository.

Then, using JDK 8, run these commands from the repository root in PowerShell:

```powershell
.\gradlew.bat setupDecompWorkspace
.\gradlew.bat build
```

The built JAR is in `build/libs/`.

## License

Camelopard Updater is available under the [MIT License](LICENSE).
