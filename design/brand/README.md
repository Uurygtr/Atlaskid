# AtlasKid application icon

`atlas-icon.svg` is the single authoritative icon, based on the owner-approved
design references. Keep the A, orbit, star and colors consistent. Do not make
independent platform-specific redesigns. The generated files are checked in so
each platform build is reproducible without running the generator.

To deliberately update the icon after owner approval, run `npm install` and
`npm run generate` in `scripts/brand-assets`, review the results at small sizes,
and commit the source and every generated asset together. Android's adaptive
foreground keeps the mark inside the launcher's safe area; the Child app header
uses the generated brand image; iOS gets an opaque
1024-pixel app icon; Windows gets a multi-resolution ICO.
