# Migrating Hilt's Android lifecycle to Metro (custom scopes)

This branch reproduces **Hilt's entire component/scope hierarchy** on top of
[Metro](https://github.com/ZacSweers/metro), including the parts Metro/metrox don't ship
out of the box: `@AndroidEntryPoint`-style member injection, an `ActivityComponent` /
`ActivityRetainedComponent` split, and `@HiltViewModel` (plain **and** assisted) — all wired
through `androidx` `ViewModelProvider` and `SavedStateHandle` exactly like Hilt.

Everything lives in **`core/metro`**.

## The one idea that makes it all work

> **Each Hilt component becomes a Metro `@GraphExtension`. The parent → child link is declared by
> annotating the child graph's `Factory` with `@ContributesTo(parentScope)`.**

That single pattern rebuilds Hilt's component tree. A child graph is *created from* its parent
(`parentGraph as ChildGraph.Factory).create(...)`), and Metro wires the nesting purely by scope.

```kotlin
@GraphExtension(scope = ActivityRetainedScope::class)
interface ActivityRetainedGraph {
    @ContributesTo(AppScope::class)          // <-- "my parent is the AppScope graph"
    @GraphExtension.Factory
    fun interface Factory { fun create(): ActivityRetainedGraph }
}
```

## Scope hierarchy

| Hilt | This branch (Metro `@GraphExtension`) | Lifetime |
|---|---|---|
| `@HiltAndroidApp` / `SingletonComponent` | `AppGraph` `@GraphExtension(AppScope)` (child of the `MetroAppScope` root graph) | app process |
| `ActivityRetainedComponent` / `@ActivityRetainedScoped` | `ActivityRetainedGraph` `@GraphExtension(ActivityRetainedScope)` | per-Activity, **survives config change** |
| `ActivityComponent` / `@ActivityScoped` | `ActivityGraph` `@GraphExtension(ActivityScope)` | per-Activity **instance** (dies on config change) |
| `ViewModelComponent` / `@ViewModelScoped` | `ViewModelGraph` `@GraphExtension(ViewModelScope)` | per-ViewModel |
| `@AndroidEntryPoint` (member injection) | `MetroAppComponentFactory` + `MembersInjector` multibinding | — |
| `@HiltViewModel` | `@ContributesIntoMap @ViewModelKey` + `MetroViewModelFactory` | — |
| `HiltViewModelFactory` | `MetroViewModelFactory : ViewModelProvider.Factory` | — |

```mermaid
graph TD
    Root["MetroAppScope\n(root graph)"]
    App["AppGraph\n@GraphExtension(AppScope)"]
    Retained["ActivityRetainedGraph\n@GraphExtension(ActivityRetainedScope)\n(survives config change)"]
    Act["ActivityGraph\n@GraphExtension(ActivityScope)\n(per Activity instance)"]
    VM["ViewModelGraph\n@GraphExtension(ViewModelScope)"]
    Root -->|"Factory @ContributesTo(MetroAppScope)"| App
    App -->|"Factory @ContributesTo(AppScope)"| Retained
    Retained -->|"Factory @ContributesTo(ActivityRetainedScope)"| Act
    Retained -->|"Factory @ContributesTo(ActivityRetainedScope)"| VM
```

`ViewModelGraph` hangs off **`ActivityRetainedGraph`** (not `ActivityGraph`) — mirroring Hilt, so
ViewModels survive configuration changes.

## 1. Application + Activity injection — replacing `@AndroidEntryPoint`

Activities are instantiated by the framework, so they can't be constructor-injected. Hilt solves
this with a bytecode-rewritten base class; here it's solved with an **`AppComponentFactory`**
(`androidx.core.app.AppComponentFactory`, API 28+) — `MetroAppComponentFactory`.

It hooks the two framework instantiation points and manages the two Activity scopes by hand:

```kotlin
abstract class MetroAppComponentFactory : AppComponentFactory() {
    lateinit var appGraph: AppGraph
    private val activityRetainedGraphs = WeakHashMap<Activity, ActivityRetainedGraph>()
    private val activityGraphs = WeakHashMap<Activity, ActivityGraph>()

    override fun instantiateActivityCompat(cl, className, intent): Activity {
        val activity = super.instantiateActivityCompat(cl, className, intent) // framework creates it
        // ActivityRetainedGraph: born with the Activity, survives config change
        activityRetainedGraphs[activity] = (appGraph as ActivityRetainedGraph.Factory).create()
        return activity
    }

    // in a registered ActivityLifecycleCallbacks:
    override fun onActivityCreated(activity: Activity, bundle: Bundle?) {
        val retained = activityRetainedGraphs[activity] ?: return
        val currentActivityProvider = CurrentActivityProvider().apply { setInstance(activity) }
        // ActivityGraph: born in onCreate, dies in onDestroy (does NOT survive config change)
        val activityGraph = (retained as ActivityGraph.Factory).create(currentActivityProvider)
        activityGraphs[activity] = activityGraph
        injectActivity(activityGraph, activity)          // <-- @AndroidEntryPoint behavior
    }

    override fun onActivityDestroyed(activity: Activity) {
        activityGraphs.remove(activity)
        if (activity.isFinishing) activityRetainedGraphs.remove(activity) // keep across config change
    }
}
```

Two ideas make Activity injection work **without reflection**:

- **`CurrentActivityProvider`** — a tiny mutable holder. The framework-created Activity is stuffed
  into it, and `ActivityGraph` `@Provides` it as `Activity`, so anything Activity-scoped can inject
  the real Activity.
- **`MembersInjector` multibinding** — Metro generates a members-injector per entry-point Activity;
  they're collected into `Map<KClass<*>, MembersInjector<Activity>>` and invoked by class:

  ```kotlin
  // ActivityGraph
  @Multibinds(allowEmpty = true)
  val activityMembersInjectors: Map<KClass<*>, MembersInjector<Activity>>
  // MetroAppComponentFactory.injectActivity(...)
  activityGraph.activityMembersInjectors[activity::class]?.injectMembers(activity)
  ```

  This is the exact analog of `@AndroidEntryPoint` field injection — a class-keyed lookup instead
  of a generated base class. The same trick injects the `Application`
  (`applicationMembersInjector` on `AppGraph`).

## 2. ViewModels — replacing `@HiltViewModel` + `HiltViewModelFactory`

`MetroViewModelFactory` is a normal `androidx` `ViewModelProvider.Factory`, scoped to the retained
graph, that the host Activity exposes as its `defaultViewModelProviderFactory`:

```kotlin
// MainActivity
override val defaultViewModelProviderFactory: ViewModelProvider.Factory
    get() = metroViewModelFactory.getOrDefault(super.defaultViewModelProviderFactory)
```

Because it's the default factory, the standard Compose `viewModel()` (wrapped here as
`metroViewModel()`) resolves through it — a true drop-in for `hiltViewModel()`.

On each `create(modelClass, extras)` it spins up a **`ViewModelGraph`** for that ViewModel, handing
in the `CreationExtras` (which carry `SavedStateHandle` + `Application`, provided just like Hilt):

```kotlin
@ContributesBinding(ActivityRetainedScope::class)
@Inject
class MetroViewModelFactory(val activityRetainedGraph: ActivityRetainedGraph) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        val g = (activityRetainedGraph as ViewModelGraph.Factory).create(extras)
        g.assistedFactoryProviders[modelClass]?.let { return it().create(extras) as T } // assisted
        g.viewModelProviders[modelClass]?.let { return it() as T }                      // plain
        throw IllegalArgumentException("Unknown model class $modelClass")
    }
}

// ViewModelGraph provides Hilt-equivalent SavedStateHandle / Application from CreationExtras
@Provides fun provideSavedStateHandle(e: CreationExtras) = e.createSavedStateHandle()
@Provides fun provideApplication(e: CreationExtras) = e[APPLICATION_KEY]!!
```

Three flavors of ViewModel are supported via three multibinding maps on `ViewModelGraph`:

| ViewModel style | Map | How you author it |
|---|---|---|
| Plain | `viewModelProviders: Map<KClass, Provider<ViewModel>>` | `@ContributesIntoMap(ViewModelScope) @ViewModelKey @Inject` |
| Assisted (extras only) | `assistedFactoryProviders: Map<KClass, Provider<ViewModelAssistedFactory>>` | factory takes `CreationExtras` |
| Manually assisted (extra args) | `manualAssistedFactoryProviders: Map<KClass, Provider<ManualViewModelAssistedFactory>>` | call site passes a `creationCallback { create(...) }` lambda |

The manually-assisted path mirrors Hilt's `hiltViewModel(creationCallback = ...)` — the
`metroViewModel<VM, Factory> { create(...) }` overload builds an inline `ViewModelProvider.Factory`
that pulls your factory out of the map and invokes your lambda.

## 3. Incremental migration: one flag flips Hilt ⇄ Metro

Every call site uses `injectViewModel(...)`, which delegates based on a single switch:

```kotlin
@Composable inline fun <reified VM : ViewModel> injectViewModel(...): VM =
    if (MetroConfig.USE_METRO) metroViewModel(...) else hiltViewModel(...)
```

So the whole app can run on Hilt or Metro by flipping `MetroConfig.USE_METRO` — which is what makes
this a side-by-side comparison rather than a one-way rewrite.

## Status / rough edges

This is an exploration branch (see the commit history) — the DI wiring works end-to-end, but there's
cleanup to do. Known rough spots worth discussing:

- `ActivityRetainedGraph` is created in `instantiateActivityCompat` and only dropped on
  `isFinishing`; the config-change "survival" story deserves a hard look.
- `CurrentActivityProvider` is a `lateinit`/mutable-holder bridge; open to a cleaner idiom.
- The `MembersInjector`-multibinding + `AppComponentFactory` approach reimplements a chunk of what
  `@AndroidEntryPoint` does — feedback on whether metrox should absorb any of this is very welcome.
