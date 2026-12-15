---
status: accepted
date: 2026-12-15
decision-makers: Claude Code, on the owner's delegation (amendment A6)
---

# ADR-0021: Gradle dependencies of the image builds in CI

## Context and Problem Statement

CI builds the service images on a new runner each time ([ADR-0019](0019-local-environment-with-docker-compose-profiles.md)). The JVM builds keep their Gradle cache in a BuildKit cache mount, which starts empty on a new runner, so every run downloaded every library and plugin of the three services again. One run of phase 1 failed because of it: Maven Central and the Gradle Plugin Portal answered "429 Too Many Requests" ([runbook](../../operations/runbook.md#a-jvm-image-build-fails-in-ci-received-status-code-429-from-server-too-many-requests)). The Java job downloads the same dependencies on the runner itself. setup-gradle caches them there, but that cache serves only the exact same build files, and only runs on `develop` save it.

How do the JVM image builds in CI get their dependencies without downloading them on every run?

## Decision Drivers

- A run downloads only the dependencies that no earlier run had, even after a change to the build files.
- A local `task up` works as before, with no step that exists only for CI.
- Nothing relies on BuildKit keeping a cache mount between two separate builds. Its garbage collection may remove one as soon as a build ends: in a test builder with the default settings, the cache mount of one build was gone before the next build started.
- Documented features of Gradle, Docker and GitHub Actions, and no new third-party action.

## Considered Options

1. The Java job saves the dependencies it downloaded, and the stack job gives the closest saved match to the image builds as Gradle's read-only dependency cache
2. The content of the cache mount moved in and out of BuildKit around each run, with `actions/cache` and the `buildkit-cache-dance` action
3. More retries in Gradle, with a longer wait between them
4. The JARs built by the Java job and copied into the images

## Decision Outcome

Chosen option: "The Java job saves the dependencies, and the image builds read them", because it removes the downloads themselves with documented features only, and leaves the local build unchanged:

- Before its build, the Java job looks up whether the dependencies of the current build files are saved. The key holds the runner's system and architecture and a hash of the version catalog, the wrapper properties and every `*.gradle.kts` file. If no entry has that key, then after a successful build the job copies the `caches/modules-2` folder of its Gradle user home, without the lock files and `gc.properties`, as Gradle's documentation asks, and saves the copy with `actions/cache`.
- The stack job restores the entry with the same key or, after a change to the build files, the newest older entry. It turns the folder into a local image with `docker import`, and names the image in the `GRADLE_DEPENDENCIES` variable, which the Compose file passes to the three JVM builds.
- [`services/jvm-service.Dockerfile`](../../../services/jvm-service.Dockerfile) mounts that image, read-only, in the Gradle step, and points `GRADLE_RO_DEP_CACHE` at it. Gradle uses what it finds there and downloads only the rest, into the cache mount. The argument defaults to `scratch`, an empty image, so a local build is the same as before.

### Consequences

- Good, because a run downloads only the dependencies that changed since the last save, and none when the build files did not change.
- Good, because the saved dependencies come from a Gradle run on the runner itself, where they are plain files, and reach Gradle within a single build step, so BuildKit's garbage collection cannot remove them on the way.
- Good, because the local build and `task up` do not change.
- Bad, because the read-only dependency cache is an incubating feature of Gradle. If it changed, the image builds would download the dependencies again, as before this decision, without failing.
- Bad, because the Java and stack jobs run at the same time. The first run after a change to the build files restores an older entry, and its image builds download the difference.
- Bad, because CI does not get faster. The runners download quickly, and the image builds spend most of their time configuring Gradle and compiling the build logic. Restoring the dependencies and importing them as an image adds about ten seconds to the stack job.
- Bad, because the entries take room in the cache storage of the repository, which holds 10 GB by default. GitHub removes an entry that no run used for 7 days.
- Neutral, because the Gradle distribution is still downloaded from services.gradle.org on every run. That download never hit a limit.

### Confirmation

- The tasks of the Java job ran with an empty Gradle user home, and the commands of the workflow copied its `modules-2` folder. In a separate BuildKit builder, the image builds of the three services then succeeded with that copy alone: each started with an empty cache mount and ran Gradle in offline mode, where a dependency that is missing fails the build.
- The log of the stack job names the restored key, and the step that hands the dependencies over runs only when an entry was restored.
- On pull request #9, the first run found no entry and saved one of 174 MiB. Its rerun restored that entry, and the image that the builds mounted had the digest that `docker import` had printed.

## Pros and Cons of the Options

### The Java job saves the dependencies, and the image builds read them

- Good, because the dependencies come from a build that downloads them anyway. Gradle documents both the copy of `modules-2` and the read-only cache for this case, under "Dealing with ephemeral builds".
- Good, because an older entry still serves most dependencies.
- Bad, because the two jobs share the cache key, which the workflow writes once, as a YAML anchor.

### Content of the cache mount moved in and out around each run

- Good, because the image builds would reuse exactly what earlier image builds had downloaded.
- Bad, because it needs a third-party action, and the content must stay in BuildKit between separate builds, which its garbage collection does not promise.

### More retries in Gradle

- Good, because it is a change of settings only.
- Bad, because every run would still download every dependency, which is what the rate limit counts, and would only wait longer before it fails.

### JARs built by the Java job

- Good, because the images would need no Gradle at all.
- Bad, because the images would no longer build from source alone, as ADR-0019 decided, and the stack job would have to wait for the Java job.

## More Information

- Gradle's documentation on [ephemeral builds](https://docs.gradle.org/9.9.4/userguide/dependency_caching.html#sec:ephemeral-ci-cache), with the copy of the dependency cache and the shared read-only cache; GitHub's [dependency caching](https://docs.github.com/en/actions/reference/workflows-and-actions/dependency-caching), with the restore keys; BuildKit's [garbage collection](https://docs.docker.com/build/cache/garbage-collection/).
- The [CI/CD guide](../../operations/ci-cd.md#dependencies-of-the-jvm-image-builds) describes the steps in the workflow.
- Revisit if Gradle changes the read-only cache, or when phase 8 publishes the images, because their builds may then run in another job.
