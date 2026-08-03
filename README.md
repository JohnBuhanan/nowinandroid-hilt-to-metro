# Now in Android — Hilt → Metro (`metrox-hilt`)

A working migration of a full, real app ([Now in Android](https://github.com/android/nowinandroid))
from **Hilt** to **[Metro](https://github.com/ZacSweers/metro)** — including the Android lifecycle
pieces Metro doesn't ship out of the box: `@AndroidEntryPoint`-style member injection, an
`ActivityComponent` / `ActivityRetainedComponent` / `ViewModelComponent` / `FragmentComponent`
hierarchy, `@HiltViewModel` (plain **and** assisted), `@HiltWorker`, and a Hilt-parity test harness.

The whole app runs on **either DI system**, chosen by a single `useMetroxHilt` Gradle property — so
this is a side-by-side comparison, not a one-way rewrite.

## The core idea

> **Every Hilt component becomes a Metro `@GraphExtension`, and the parent → child link is declared
> by annotating the child graph's `Factory` with `@ContributesTo(parentScope)`.**

That one pattern reproduces Hilt's entire component tree:

```mermaid
graph TD
    Root["MetroAppScope\n(root graph)"]
    App["AppGraph\n@GraphExtension(AppScope)\n≈ SingletonComponent"]
    Retained["ActivityRetainedGraph\n@GraphExtension(ActivityRetainedScope)\n≈ ActivityRetainedComponent"]
    Act["ActivityGraph\n@GraphExtension(ActivityScope)\n≈ ActivityComponent"]
    Frag["FragmentGraph\n@GraphExtension(FragmentScope)\n≈ FragmentComponent"]
    VM["ViewModelGraph\n@GraphExtension(ViewModelScope)\n≈ ViewModelComponent"]
    Root -->|"Factory @ContributesTo(MetroAppScope)"| App
    App -->|"Factory @ContributesTo(AppScope)"| Retained
    Retained -->|"Factory @ContributesTo(ActivityRetainedScope)"| Act
    Retained -->|"Factory @ContributesTo(ActivityRetainedScope)"| VM
    Act -->|"Factory @ContributesTo(ActivityScope)"| Frag
```

| Hilt | This project |
|---|---|
| `SingletonComponent` | `AppScope` + `AppGraph` |
| `ActivityRetainedComponent` | `ActivityRetainedScope` + `ActivityRetainedGraph` |
| `ActivityComponent` | `ActivityScope` + `ActivityGraph` |
| `ViewModelComponent` | `ViewModelScope` + `ViewModelGraph` |
| `FragmentComponent` | `FragmentScope` + `FragmentGraph` |
| `@AndroidEntryPoint` | `MetroAppComponentFactory` + `MembersInjector` multibinding |
| `@HiltViewModel` | `@ContributesIntoMap @ViewModelKey` + `MetroViewModelFactory` |
| `@HiltWorker` | `MetroWorkerFactory` + `Configuration.Provider` |
| `@HiltAndroidTest` | `InjectionRule` + `MetroTestApplication` + `TestAppGraph` |

## Docs

- **[Architecture: the lifecycle & scopes](docs/metro-di-lifecycle.md)** — how `MetroAppComponentFactory`
  drives Application/Activity injection and the Activity scopes, and how `MetroViewModelFactory`
  recreates `@HiltViewModel` (plain / assisted / manually-assisted) through `androidx` `ViewModelProvider`.
- **[Migration guide](docs/migration-guide.md)** — the four `metrox-hilt` pieces
  (`gradle` / `runtime` / `compose` / `testing`) and a step-by-step cookbook for converting each Hilt
  construct (`@Module`, `@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`, `@HiltWorker`, …).
- **[Testing across Hilt and Metro](docs/testing.md)** — the `InjectionRule` / `MetroTestRunner` /
  `MetroTestApplication` harness that runs the same tests on either DI system.

## The switch

Everything is gated on a Gradle property surfaced as `MetroConfig.USE_METRO`. Flipping it swaps the DI
plugin + dependencies, the active source set, the `Application`, the instrumentation runner, and how
`injectViewModel()` resolves — no changes at the call sites.

## Building & running

Standard Gradle / Android Studio. Import the project and run the `app` configuration; the `demoDebug`
variant needs no backend. Toggle `useMetroxHilt` to build the Metro or Hilt variant.

## Status

This is an exploration branch — the DI wiring works end-to-end (the app launches and syncs on Metro),
but there are known rough edges and TODOs (e.g. `ViewComponent`/`ViewWithFragmentComponent`,
`BroadcastReceiver`/`Service` injection, and Robolectric `/test` support). They're called out inline
in the docs, and feedback from the Metro community is very welcome.

---

Based on Google's open-source [Now in Android](https://github.com/android/nowinandroid) sample
(Apache 2.0), repurposed to demonstrate a Hilt → Metro DI migration.
