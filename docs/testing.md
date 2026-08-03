# Testing across Hilt and Metro (`metrox-hilt-testing`)

Tests run on **either** DI system behind the same `MetroConfig.USE_METRO` switch used by the app, and
the API mirrors Hilt's (`HiltAndroidRule` + `HiltTestApplication`) so test classes barely change.

Five pieces make it work, all in `core/metro-test`.

## The pieces

### `MetroTestRunner` — picks the test `Application`

An `AndroidJUnitRunner` that installs `MetroTestApplication` or `HiltTestApplication` depending on the
flag. Point `testInstrumentationRunner` at it.

```kotlin
class MetroTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader, name: String, context: Context): Application {
        val app = if (MetroConfig.USE_METRO) {
            MetroTestApplication::class.java.name
        } else {
            HiltTestApplication::class.java.name
        }
        return super.newApplication(cl, app, context)
    }
}
```

### `MetroTestApplication` — exposes the `AppGraph`

A test `Application` that gets the real app graph member-injected into it (via the same
`MembersInjector`-map mechanism the app uses — see the [architecture doc](metro-di-lifecycle.md)),
and exposes it for the rule to build a `TestAppGraph`.

```kotlin
@ContributesTo(AppScope::class)
interface MetroTestApplicationModule {
    @Binds @IntoMap @ClassKey(MetroTestApplication::class)
    fun bindsMetroTestApplication(
        instance: MembersInjector<MetroTestApplication>,
    ): MembersInjector<Application>
}

class MetroTestApplication : Application() {
    @Inject lateinit var appGraph: AppGraph
}
```

### `TestAppScope` + `TestAppGraph` — the test-only graph extension

A graph extension off `AppScope` (mirroring how you'd add test bindings under Hilt's
`SingletonComponent`). It holds the multibinding of **per-test** member injectors.

```kotlin
@GraphExtension(scope = TestAppScope::class)
interface TestAppGraph {
    @Multibinds(allowEmpty = true)
    val testMembersInjector: Map<KClass<*>, MembersInjector<MetroTest>>

    @ContributesTo(AppScope::class)
    @GraphExtension.Factory
    fun interface Factory {
        // NOTE: intentionally NOT named `create` — a bare `create()` collided with
        // ActivityRetainedGraph.Factory's `create()`. Give each graph factory a distinct signature.
        fun createTestAppGraph(): TestAppGraph
    }
}
```

> **Gotcha worth knowing:** graph-extension `Factory` functions with identical signatures can
> collide. Naming this one `createTestAppGraph()` (instead of `create()`) resolves it.

### `MetroTest` — the marker test classes implement

```kotlin
interface MetroTest
```

### `InjectionRule` — one rule, both DI systems

Delegates to `HiltAndroidRule` or an internal `MetroInjectionRule` based on the flag. The Metro path
pulls the `AppGraph` off `MetroTestApplication`, spins up a `TestAppGraph`, and injects the test via
the `testMembersInjector` map.

```kotlin
class InjectionRule(private val testInstance: MetroTest) : TestRule {
    private val delegateRule: TestRule by lazy {
        if (MetroConfig.USE_METRO) MetroInjectionRule(testInstance)
        else HiltAndroidRule(testInstance)
    }
    // …delegates apply()/inject()…

    private class MetroInjectionRule(private val testInstance: MetroTest) : TestRule {
        private val app = ApplicationProvider.getApplicationContext<MetroTestApplication>()
        fun inject() {
            val testAppGraph = (app.appGraph as TestAppGraph.Factory).createTestAppGraph()
            testAppGraph.testMembersInjector[testInstance::class]!!.injectMembers(testInstance)
        }
        // …
    }
}
```

## Writing a test

1. Implement `MetroTest`.
2. Add `@get:Rule val injection = InjectionRule(this)` and your `@Inject` fields.
3. Add a per-test module binding this test's `MembersInjector` into the map, contributed to
   `TestAppScope`:

```kotlin
@ContributesTo(TestAppScope::class)
interface FooTestModule {
    @Binds @IntoMap @ClassKey(FooTest::class)
    fun bindsFooTest(instance: MembersInjector<FooTest>): MembersInjector<MetroTest>
}
```

```kotlin
class FooTest : MetroTest {
    @get:Rule val injection = InjectionRule(this)
    @Inject lateinit var repository: TopicsRepository
    // repository is injected on either Hilt or Metro builds
}
```

The `MetroGraph` root graph is generated into the **`androidTest`** source set for instrumented runs
(see the Gradle section of the [migration guide](migration-guide.md)).

## TODO: Robolectric tests in `/test`

Robolectric can't use `MetroAppComponentFactory`, so JVM unit tests need a second runner
(`MetroRobolectricTestRunner`?) that instantiates the graphs the same way the factory does — the
graph-creation logic should be shareable. The per-test `MembersInjector` module is identical to the
`/androidTest` case above (contributed to `TestAppScope`).
