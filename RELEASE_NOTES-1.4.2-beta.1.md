# Modular Machinery: Community Edition More Extensions 1.4.2-beta.1

This prerelease is based on the official 1.4.1 release and contains targeted fixes for issues #8 and #9.

## Changes

- Custom hatch blocks now emit one hatch item containing the hatch's own serialized item, fluid, gas, and energy state when destroyed by an explosion. Third-party capability or escrow state is not included.
- The `MixinRecipeCraftingContext` helper is now a private instance method, addressing the non-private static helper rejected by Cleanroom's Mixin subsystem in 1.4.1.

## Verification and known limitations

- Clean build passed with Gradle 8.14.5 / JDK 17, including compile, reobfuscation, and `verifyJarDoesNotBundleMouseTweaks`.
- All 199 tests across 33 suites passed with zero failures, errors, or skips.
- The final JAR reports version `1.4.2-beta.1`, contains the Mixin config and generated refmap, and its packaged helper is private and non-static.
- A real Cleanroom startup confirming Mixin application has not been completed.
- In-game explosion behavior has not been tested. Vanilla bytecode inspection indicates the hatch item is created after the same explosion's entity-damage pass; later explosions or fire can still destroy dropped items.
- Treat this as a beta for testing, not as a verified production release.

Minecraft 1.12.2. Existing 1.4.1 compatibility identifiers are unchanged.
