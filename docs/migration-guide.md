# Hilt → Metro migration guide (`metrox-hilt`)

This is a step-by-step guide for moving a Hilt app to [Metro](https://github.com/ZacSweers/metro)
**incrementally**, keeping both DI systems wired at once and flipping between them with a single
Gradle property. It's the pattern used to migrate [Now in Android](https://github.com/android/nowinandroid).

> **The switch:** everything is gated on a `useMetroxHilt` Gradle property, surfaced to code as
> `MetroConfig.USE_METRO` (a `BuildConfig` field). Flipping it swaps the DI plugin + dependencies,
> the active source set, the `Application`, the instrumentation runner, and how `injectViewModel()`
> resolves — so the same app runs on Hilt **or** Metro with no source changes at the call sites.

Conceptually the support code is four pieces. In this repo they live in `build-logic/convention`
(gradle), `core/metro` (runtime + compose) and `core/metro-test` (testing); the names below are how
they'd factor into a reusable `metrox-hilt` library.

---

## 1. `metrox-hilt-gradle`

Responsible for the build-time wiring behind `useMetroxHilt`:

1. Reads the **`useMetroxHilt`** Gradle property.
2. Switches the applied **plugin + dependencies** between Hilt and Metro.
3. Switches the active **source set** between `src/hilt` and `src/metro`.
4. When `useMetroxHilt=true`:
   1. Registers a **generated `AndroidManifest.xml`** as an additional manifest source (merged in later).
   2. Runs a `GenerateMetroGraphTask` (`@CacheableTask`) that, per compilation, generates:
      - A **barebones root graph** `MetroGraph.kt` — `@DependencyGraph(scope = MetroAppScope::class)` —
        into `main` for app builds, or into `androidTest` for instrumented runs.
      - A **`GeneratedMetroAppComponentFactory`** extending `MetroAppComponentFactory`, whose only job is:
        ```kotlin
        override fun createAppGraph(app: Application): AppGraph =
            (createGraph<MetroGraph>() as AppGraph.Factory).create(app)
        ```
        i.e. `createGraph<MetroGraph>()`, then inject the current `Application` and every `Activity`
        created from then on (see [runtime](#2-metrox-hilt-runtime) and the
        [architecture doc](metro-di-lifecycle.md)).
      - An **`AndroidManifest.xml`** that sets
        `android:appComponentFactory="…GeneratedMetroAppComponentFactory"`.

Because `MetroGraph` is only the empty root, everything real is contributed into it by
`@ContributesTo`/`@ContributesIntoMap` from across the app — nothing app-specific is hard-coded into
the generated file.

**Open questions / TODO**
- This whole task could likely become a **Metro compiler extension** instead of KotlinPoet codegen.
- Need to watch for **redundant work when a `MetroGraph` exists in multiple places** (app + androidTest
  + potential future `test`), since each compilation generates its own root graph.

---

## 2. `metrox-hilt-runtime`

Holds the Metro **graph extensions + scopes** that are 1:1 analogs of Hilt's components, plus the
framework factories.

| Hilt component | Metro analog (scope + `@GraphExtension`) |
|---|---|
| `SingletonComponent` | `AppScope` + `AppGraph` |
| `ActivityRetainedComponent` | `ActivityRetainedScope` + `ActivityRetainedGraph` |
| `ActivityComponent` | `ActivityScope` + `ActivityGraph` |
| `ViewModelComponent` | `ViewModelScope` + `ViewModelGraph` |
| `FragmentComponent` | `FragmentScope` + `FragmentGraph` |
| `ViewComponent`, `ViewWithFragmentComponent` | **TODO** |

Each analog is a `@GraphExtension(scope = XScope)` whose `Factory` is `@ContributesTo(parentScope)`,
which is what chains them into Hilt's hierarchy. See the
[architecture doc](metro-di-lifecycle.md) for the full graph tree and lifecycle management.

Also contains the framework **factories** for ViewModels, Fragments, and Workers.

**Not yet attempted:** `BroadcastReceiver` and `Service` injection — unclear yet whether any runtime
classes are needed there.

### Letting Hilt tolerate a missing `ViewModelProvider.Factory`

When `useMetroxHilt` routes ViewModels through Metro, the Hilt graph must be told it's OK that no
`ViewModelProvider.Factory` is bound. This is currently hard-coded; the clean version is an optional
binding module:

```kotlin
@Module
@InstallIn(ActivityComponent::class)
interface OptionalViewModelProviderModule {
    @BindsOptionalOf
    fun bindOptionalViewModelProviderFactory(): ViewModelProvider.Factory
}
```

---

## 3. `metrox-hilt-compose`

Wraps `hiltViewModel()` and `metroViewModel()` into a single **`injectViewModel()`** that picks the
right one based on `MetroConfig.USE_METRO`. It covers all three forms: plain injection, assisted
injection, and manually-assisted injection (`creationCallback { ... }`).

```kotlin
@Composable inline fun <reified VM : ViewModel> injectViewModel(/* … */): VM =
    if (MetroConfig.USE_METRO) metroViewModel(/* … */) else hiltViewModel(/* … */)
```

---

## 4. `metrox-hilt-testing`

Contains `MetroTestApplication`, `InjectionRule`, `MetroTest`, `MetroTestRunner`, and
`TestAppGraph` / `TestAppScope`.

- `MetroTestApplication` exposes the app's `AppGraph`; `InjectionRule` uses it to build a `TestAppGraph`.
- `InjectionRule` wraps `HiltAndroidRule` and a Metro rule so tests switch DI systems automatically.

Full details in the [testing guide](testing.md).

---

# Migration cookbook

Once the four pieces are in place, migrating each Hilt construct is mechanical.

## `@Module` Hilt modules

Add `@ContributesTo(<analog scope>)` matching the module's `@InstallIn` component. Keep the Hilt
annotations — the module now feeds both graphs.

```kotlin
@Module
@InstallIn(SingletonComponent::class)
@ContributesTo(AppScope::class)
internal abstract class FooModule {
    @Binds
    abstract fun bindsFoo(impl: FooImpl): Foo
}
```

## `@HiltAndroidApp` Applications (member injection)

Add a module (directly above the `Application`, or in the module's `/metro` source set) that binds a
`MembersInjector` for the app into the application injector map:

```kotlin
@ContributesTo(AppScope::class)
interface FooApplicationModule {
    @Binds @IntoMap @ClassKey(FooApplication::class)
    fun bindsFooApplication(instance: MembersInjector<FooApplication>): MembersInjector<Application>
}
```

*(This boilerplate could likely be a Metro extension.)*

## `@AndroidEntryPoint` Activities (member injection)

Same pattern, keyed into the **Activity** injector map, contributed to `ActivityScope`:

```kotlin
@ContributesTo(ActivityScope::class)
interface MainActivityModule {
    @Binds @IntoMap @ClassKey(MainActivity::class)
    fun bindsMainActivity(instance: MembersInjector<MainActivity>): MembersInjector<Activity>
}
```

If the Activity **hosts ViewModels**, also expose the Metro `ViewModelProvider.Factory` as its
default (injected optionally so it's only present when `useMetroxHilt=true`):

```kotlin
@AndroidEntryPoint
class FooActivity : ComponentActivity() {
    @Inject
    lateinit var metroViewModelFactory: Optional<ViewModelProvider.Factory>

    override val defaultViewModelProviderFactory: ViewModelProvider.Factory
        get() = metroViewModelFactory.getOrDefault(super.defaultViewModelProviderFactory)
}
```

## `@AndroidEntryPoint` Fragments (member injection)

Same member-injector pattern, keyed into a **Fragment** injector map:

```kotlin
@ContributesTo(AppScope::class)
interface FooFragmentModule {
    @Binds @IntoMap @ClassKey(FooFragment::class)
    fun bindsFooFragment(instance: MembersInjector<FooFragment>): MembersInjector<Fragment>
}
```

Fragments reuse their **host Activity's** `ViewModelProvider.Factory`, so there's nothing to override
at the Fragment level.

## `@HiltViewModel` ViewModels

Add the Metro multibinding annotations alongside the Hilt one — constructor injection is shared:

```kotlin
@ContributesIntoMap(ViewModelScope::class)
@ViewModelKey(FooViewModel::class)
@HiltViewModel
class FooViewModel @Inject constructor(
    private val dep1: Dep1,
    dep2: Dep2,
) : ViewModel() { /* … */ }
```

- **Assisted injection caveat:** Hilt can choke on a ViewModel that also carries a Metro assisted
  factory, due to a known Hilt bug with generics that the Metro annotations trigger. The workaround is
  to move the Hilt and Metro factories **out of the ViewModel** and into their respective
  `/hilt` and `/metro` source sets.
- **Compose call sites:** replace `hiltViewModel()` with `injectViewModel()` everywhere.

## `@HiltWorker` Workers

Switch WorkManager between Hilt and Metro via a `Configuration.Provider` that supplies the right
`WorkerFactory`:

```kotlin
@ContributesTo(AppScope::class)
interface ConfigurationModule {
    @Provides @Singleton
    fun provideConfiguration(workerFactory: WorkerFactory): Configuration =
        Configuration.Builder().setWorkerFactory(workerFactory).build()
}
```

On the Metro side, `MetroWorkerFactory` is a `@ContributesBinding(AppScope) WorkerFactory` backed by a
`Map<KClass<out ListenableWorker>, WorkerInstanceFactory<*>>` multibinding. This approach removes the
need for `EntryPointAccessors` in workers. *(The full set of WorkManager init paths still needs
exploration for a more comprehensive solution.)*

## `@HiltAndroidTest` tests in `/androidTest`

Bind a `MembersInjector` for the test into the **test** injector map, contributed to `TestAppScope`:

```kotlin
@ContributesTo(TestAppScope::class)
interface FooTestModule {
    @Binds @IntoMap @ClassKey(FooTest::class)
    fun bindsFooTest(instance: MembersInjector<FooTest>): MembersInjector<MetroTest>
}
```

See the [testing guide](testing.md) for the runner/rule machinery.

## `@HiltAndroidTest` Robolectric tests in `/test` — **TODO**

Robolectric can't use `MetroAppComponentFactory`, so this needs a second runner
(`MetroRobolectricTestRunner`?) that instantiates the graphs the same way `MetroAppComponentFactory`
does, just for JVM unit tests. The graph-creation logic should be shareable. The per-test
`MembersInjector` module is the same as the `/androidTest` case above.

---

# Gotchas

- **Metro does not auto-bridge modules the way Hilt does.** A dependency chain `A → B → C` requires
  `A` to depend on **both** `B` and `C`; expect to fix up some Gradle dependencies during migration.
- **`EntryPointAccessors` usages** can generally be replaced by reading the needed types **directly
  off the relevant Metro graph**.
