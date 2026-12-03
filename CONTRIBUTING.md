# Contributing to YTD4j

Thank you for contributing to **YTD4j** (`unnatx-labs`)!

## Branching Strategy (Trunk-Based)

- `main` is always buildable and green.
- Create short-lived branches from `main`:
  - `feat/<short-description>`
  - `fix/<short-description>`
  - `refactor/<short-description>`
  - `docs/<short-description>`

## Commit Convention (Conventional Commits)

Use [Conventional Commits](https://www.conventionalcommits.org/) so changelogs and release notes stay clean and automated:

- `feat: add playlist range selection dialog`
- `fix: terminate child ffmpeg process on download cancel`
- `refactor: extract yt-dlp progress parser`
- `test: add ArchUnit hexagonal boundary rules`
- `ci: add macOS jpackage release job`
- `docs: update local build instructions`
- `chore: bump FlatLaf to 3.5.4`

## Architecture Rules

All pull requests must pass `mvn clean verify`, including ArchUnit tests:

1. `domain` must not depend on any external framework (`spring`, `swing`, `jackson`, etc.) or other layers.
2. `application` must depend only on `domain` (and SLF4J logging).
3. `ui` must not depend on `infrastructure`.
4. `infrastructure` must not depend on `ui`.
5. No cyclic dependencies between layers.
6. All Swing UI mutations must execute on the Event Dispatch Thread (EDT).

## Release Process

Releases follow **Semantic Versioning (`vMAJOR.MINOR.PATCH`)**:
1. Update `CHANGELOG.md` and release version in `pom.xml`.
2. Create an annotated tag `git tag -a vX.Y.Z -m "Release vX.Y.Z"`.
3. Push the tag to trigger the automated Windows/macOS/Linux GitHub Release workflow.
