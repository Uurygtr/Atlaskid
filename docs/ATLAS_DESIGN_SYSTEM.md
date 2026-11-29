# Atlas Design System — implementation preview

Atlas is a restrained family of semantic colours, system typography, generous spacing and quiet surfaces. It is in development and is not design acceptance.

## Android Parent

`ParentActivity.kt` defines separate light and dark Material 3 semantic schemes, 20 dp panels, 24 dp page insets and 48 dp minimum action heights. Native outlined Material icons are used consistently in four navigation destinations. Layout is scrollable and uses flexible widths. Navigation preserves the existing parent API actions. Parent UI strings have Turkish/English variants for this screen; backend error messages may remain Turkish. Status and navigation bar contrast follows the system theme.

## Android Child

`AtlasDesign.kt` provides light/dark semantic schemes. Academy now uses a typographic introduction, a learning progress surface and icon-led activities. Active time uses semantic theme colours. A root surface supplies readable default content colours. Other screens and localized strings remain to be migrated; this is not full dark-mode or accessibility certification.

## Windows and iOS

Windows adds a left navigation rail linked to existing actions; the rest of its interface and Dark Mode are not yet redesigned. SwiftUI adds `AtlasDesign` and `AtlasPanel` with system-adaptive surfaces plus separated sections. iOS is uncompiled on Windows and its localization/accessibility have not been verified.

## Principles and remaining validation

Use system fonts, semantic colours, 8/14/20/24 dp spacing, 20–24 dp panel radii, 48 dp minimum interactive targets where implemented, native Material or SF Symbols, and low elevation. No animation was added; motion rules remain to be designed. Responsive breakpoints, comprehensive interaction states, Turkish/English coverage, assistive technology and independently verified contrast are still required across platforms.

The screenshots are actual emulators, with the child Academy offline and parent unpaired. They do not demonstrate paired dashboards, physical kiosk behavior, or iOS/Windows visuals.
