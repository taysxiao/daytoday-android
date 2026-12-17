# Third-party notices

This repository is an **unofficial** Android adaptation of *Day to Day: To do, and done* (iOS 1.0.1) by Muhammad Raufan Yusup. The original app name, concept, website copy and any original artwork remain the property of their respective author. No original iOS binary, app icon, marketing screenshot, sticker image or proprietary asset is included in this repository. The Android icon and interface drawing are original to this port or use the open-source resources below.

## Reicon glyphs 鈥?MIT

The vector glyph path data in `app/src/main/java/dev/daytoday/android/ui/GlyphPaths.kt` was extracted from the public landing page's generated art map (`muhraufan/daytoday-site`, commit `d2a7cec`), which identifies its glyphs as Reicon (<https://reicon.dev>) under the MIT License.

> MIT License
>
> Copyright (c) Reicon contributors
>
> Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
>
> The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
>
> THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

## Plus Jakarta Sans 鈥?SIL Open Font License 1.1

The bundled font files in `app/src/main/res/font/` are Plus Jakarta Sans by Tokotype, licensed under the SIL Open Font License 1.1. The full license text is included at `app/src/main/assets/licenses/PlusJakartaSans-OFL.txt` (source: <https://github.com/tokotype/PlusJakartaSans>).

## Color and grammar reference

The palette values, OKLab matrix, 4 脳 3 mesh recipe, CSS gradient angle, and sentence grammar were transcribed from the publicly served landing page of the original app at commit `d2a7cec`. The public source describes those parts as ports of `Sky.swift`, `Grammar.swift`, and `Daylight.tone`. They are used here as a behavioral specification for an independent Kotlin implementation; no Swift source or binary was copied. The public site's `sky.js` also credits its foil-band shader to glimm (<https://glimm.dev>, MIT, Copyright (c) 2026 Noman Ijaz); this Android port does not copy or include that shader.

## AndroidX, Kotlin, kotlinx.serialization, WorkManager

The build depends on open-source libraries from JetBrains and the Android Open Source Project, primarily under Apache License 2.0. Their license texts are packaged by the Gradle dependencies and are not vendored here.
