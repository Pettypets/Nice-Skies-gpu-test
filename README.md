# Nice Skies (GPU API version)

An early rebuild of Nice Skies, a RuneLite plugin that gives Old School RuneScape a sky with day and night. This version draws the sky through RuneLite's GPU API, which is not released yet.

*Created using intellectual property belonging to Jagex Limited under the terms of Jagex's Fan Content Policy. This content is not endorsed by or affiliated with Jagex.*

## What Works

- **Day and night:** old-school stepped gradients that change from day to sunset, night and sunrise.
- **Real time:** the sky follows your computer's clock. Time Offset moves the whole day by up to 12 hours.
- **Night Sky Darkness:** sets how dark the sky gets at night.
- **Fog:** distant land fades into the sky behind it.

World lighting is being worked on. There is no Sun, Moon, stars or clouds yet.

It needs RuneLite's GPU plugin. With 117 HD, or where the game has a skybox of its own, it steps aside.

## Building

This needs a RuneLite client with the GPU API, so it does not build against the normal release yet. `build.gradle` expects a build of the [gpu-api branch](https://github.com/Adam-/runelite/tree/gpu-api) in a folder called `runelite-gpu-api` next to this one. If its version is not the one in `build.gradle`, change it there.

With JDK 17 installed, `gradlew run` starts RuneLite with the plugin, and `gradlew check` runs the tests.

## Development Note

AI assistance was used during development to help write and develop the Java codebase. All features, visual ideas, edge cases, and performance checks were designed, tuned, and playtested by me.

## License

BSD 2-Clause, see [LICENSE](LICENSE).
