---
name: compose-material3-design
description: Use when designing or building Android UI with Jetpack Compose and Material 3 — screens, components, theming, color/typography tokens, dark mode, dynamic color, adaptive layouts for phones/tablets/foldables, navigation, animation, previews, accessibility, and dashboard/gauge-style data displays. Trigger on any new screen, composable, theme change, "make this look better", or UI review.
---

# Jetpack Compose + Material 3 Design

Design to Material 3 (material.io/m3) and build with Compose. Everything visual comes from the design system in `:core:designsystem` — never hardcode colors, sizes, or fonts in feature code.

## 1. Design system first

```kotlin
// :core:designsystem
@Composable
fun OcdTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= 31 ->
            if (darkTheme) dynamicDarkColorScheme(LocalContext.current) else dynamicLightColorScheme(LocalContext.current)
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, typography = OcdTypography, shapes = OcdShapes, content = content)
}
```

- Generate brand palettes with Material Theme Builder; define both light and dark schemes.
- Use semantic roles: `primary`, `onPrimary`, `surfaceContainer*`, `error`, etc. For domain status (OK / warning / fault) add an extended color scheme via `CompositionLocal`, not ad-hoc `Color(0xFF...)`.
- Spacing scale on a 4 dp grid (4, 8, 12, 16, 24, 32). Expose as tokens (`OcdSpacing.md`).
- Typography: use the M3 type scale (`displayLarge` … `labelSmall`). Use tabular/monospace figures for live numbers so digits don't jitter.
- Wrap M3 components into app components (`OcdButton`, `OcdCard`) only when you add consistent behavior; otherwise use M3 directly.

## 2. Composable rules

- Signature order: required params, `modifier: Modifier = Modifier`, optional params, trailing `content` lambda.
- Apply `modifier` to the **root** element only, once, first in the chain.
- **State hoisting**: screen composable = stateful (`collectAsStateWithLifecycle` from ViewModel) wrapping a stateless `XxxContent(uiState, onEvent)`. Previews and tests target the stateless one.
- Pass plain values and lambdas, not ViewModels, down the tree.
- Keep composables side-effect free; use `LaunchedEffect`, `DisposableEffect`, `rememberUpdatedState` for effects.
- `remember` expensive calculations; `derivedStateOf` for state derived from rapidly changing state.

## 3. Performance

- Make UI models stable: immutable `data class` with `val`s; use `kotlinx.collections.immutable` (`ImmutableList`) or enable strong skipping (default in Kotlin 2.0+ Compose compiler).
- Defer reads of fast-changing values: use lambda modifiers (`Modifier.offset { }`, `graphicsLayer { }`, `drawBehind { }`) so only layout/draw reruns, not composition — important for live gauges.
- `LazyColumn` items need stable `key`s and `contentType`.
- Check recompositions with Layout Inspector; use Baseline Profiles; test performance on release builds, not debug.

## 4. Layout & adaptive design

- Use `material3-adaptive`: `NavigationSuiteScaffold` (bar ↔ rail ↔ drawer), `ListDetailPaneScaffold`, and `WindowSizeClass` (Compact / Medium / Expanded).
- Support portrait + landscape (in-car mounts are often landscape), split-screen and foldables.
- Edge-to-edge: call `enableEdgeToEdge()` and handle `WindowInsets` (`Scaffold` content padding, `safeDrawing`).
- Avoid fixed widths; use `weight`, `fillMaxWidth(fraction)`, `widthIn(max = 600.dp)` for readable content.

## 5. Navigation

- Navigation Compose with **type-safe routes** (`@Serializable` objects/data classes).
- Each feature exposes `NavGraphBuilder.featureScreen(...)` and `NavController.navigateToFeature()` extensions; `:app` assembles the graph.
- Pass IDs, not objects, between destinations; load data in the destination's ViewModel (`SavedStateHandle.toRoute<T>()`).

## 6. Motion

- Use M3 motion tokens and `animate*AsState`, `AnimatedVisibility`, `AnimatedContent`, `Crossfade`.
- Shared element transitions for list → detail.
- Respect reduced-motion settings; keep durations ~150–400 ms; never animate essential info out of view.

## 7. Accessibility (non-negotiable)

- Touch targets ≥ 48×48 dp (M3 components enforce this; custom ones use `minimumInteractiveComponentSize()`).
- Text contrast ≥ 4.5:1 (3:1 for large text/icons); never convey status by color alone — add icon/label (fault = red **+** icon **+** text).
- `contentDescription` on meaningful icons; `null` on decorative ones.
- Custom controls: `Modifier.semantics { role = …; stateDescription = … }`, merge descendants for cards.
- Support font scaling up to 200% — use `sp` for text, test with large fonts; no truncated critical values.
- Test with TalkBack and the Accessibility Scanner.

## 8. Driving-context & diagnostics UI (this app)

- **Glanceable**: one primary number per tile, large type, units always shown (`2 450 rpm`), stale/unknown values shown as `—`, not `0`.
- High-contrast dark theme by default for night driving; avoid pure-white large surfaces.
- Clearly separate **live data**, **trouble codes (DTCs)**, and **actions** (clear codes = destructive → confirmation dialog explaining consequences).
- Show connection state persistently (disconnected / connecting / connected to adapter / ECU responding).
- Explain DTCs in plain language with severity, not only the raw `P0301`.
- Never require interaction while the vehicle is moving; warn users not to operate the app while driving.

## 9. Previews & screenshots

- `@PreviewLightDark`, `@PreviewFontScale`, `@PreviewScreenSizes` on stateless content composables with fake state.
- Add screenshot tests (Compose Preview Screenshot Testing or Roborazzi/Paparazzi) for design-system components and key screens.

## Review checklist
- [ ] No hardcoded colors/dimens/strings (strings in `strings.xml` for localization, RTL safe)
- [ ] Light + dark + dynamic color look right
- [ ] Compact and expanded widths, landscape, 200% font
- [ ] TalkBack reads sensible labels; targets ≥ 48 dp; contrast OK
- [ ] Stateless content composable has previews
