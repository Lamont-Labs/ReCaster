# Original-design visual reconstruction

This is a native, offline ReCaster visual reconstruction, not a claim of a byte-for-byte copy of the discontinued Android app.

Reference: [original product and artwork case study](https://www.storyarcinc.com/harrypotter) and [original designer screen boards](https://turnoffyourbrain.com/harry-poter-magic-caster-wand). Public design boards establish documented composition and motifs; their iPhone frames and prototype text do not establish every shipped Android state. Original Home and all settings, diagnostics, and various device/failure states were not independently verified.

| Surface | Reconstruction | What is not claimed |
| --- | --- | --- |
| Welcome and wand shop | Star-lit full cover, four illustrated pages, House crest grid, choice and pairing, preserved offline exit | Original Ollivander dialogue, actor likeness, narration and exact parallax timing |
| Spellbook and spell study | Two-column illustrated tiles, white movement traces, artwork-led study and mastery; bundled painted art for every catalog entry | The original publisher's painted image files, fonts, exact animation and original account unlock table |
| House profile and Patronus | Full-length wand portrait in each House palette, shield marks, slim level rail, local Patronus selection | Original Fan Club sync, official crests or all original Patronus assets |
| Magic Devices and casting | Dark device scene and original-style hierarchy with connection, motion and fallback paths intact | Physical-wand/box validation or metadata hidden by discontinued services |
| Duelling Club and companion tools | Illustrated club, concise active-round view, shared typography and palette across secondary screens | Original online matching, exact original scoreboards or undocumented secondary screens |
| Navigation | Floating four-icon dock (Spellbook, Duel, Devices, Wizard), with accessible labels and a Home shortcut | Unverified original Android nav behavior on every screen |

All painted backgrounds are original generated art prepared for ReCaster; no publisher artwork, audio, logos, or screenshots are embedded in the APK. Keep artwork and runtime data offline. The visual layer does not change the permanent signing key, package identifier, data stores, BLE transport, scoring, or how optional imports are handled.

The signed-release emulator gate captures Welcome, Spellbook, Profile, Devices, Duel, the Lumos detail and movement study, then records simulated practice and confirms same-signer update retention. Animation scales are disabled for deterministic static captures; that test does not establish motion fidelity or physical hardware behavior.

## Professional folio candidate

The cover, first-cast ritual, illustrated spell cards, movement plate, live trace, and spell effects use the same ink, parchment, and antique-gold treatment. The Spellbook still opens the selected illustrated spell. Its movement section now has the original practice action beside the diagram instead of at the bottom of advanced tools. An offline user may read the guide, visit Devices, and return directly to the same spell's movement section. Practice appears only for unlocked spells. No import is needed to study a bundled guide; suggested paths remain distinct from licensed diagrams and are not recognition templates.

Use this review checklist on an Android handset or emulator:
1. Open from the launcher twice, including once with the app already in the background. Enter returns to the expected page.
2. Spellbook → Lumos → Study movement. Open Devices from the study page with no wand, return, and confirm the guide is still for Lumos. Repeat with a locked spell and verify that it has no practice action.
3. Verify the gesture diagram, live status, simulator label, Profile and Devices with larger Android font settings and animations disabled. Verify the cast action never becomes a simulator credit.
4. Check a real matched cast, a miss, and an interrupted cast when the owner has the wand available. Check allowed effects and dismissal, and confirm practice progress and preferences survive a supported signed update. Simulator or emulator evidence does not substitute for these hardware checks.

All release gates and signing material remain unchanged by this candidate.

## Android listing visual parity

Archived Android listing artwork links back to the publisher's Google Play image CDN. These are promotional composites, not an authenticated recording of the discontinued app. They corroborate the studio's design boards on these points:

| Surface | Reference-supported target | In this candidate |
| --- | --- | --- |
| Spellbook | Two narrow illustrated portraits per row; the white path is large and directly above the small serif title. | Taller portraits, larger paths, reduced visible chrome. Mastery and lock information remains in accessible state, seals, and the dedicated mastery view. |
| Spell detail | Artwork fills the hero behind a large white gesture with a serif title and smaller pronunciation; no framed gesture medallion. | Removed the added portrait tooling and medallion; retained the large, crisp diagram and separate guide. |
| Wizard | Centered name; thin progress rail with level seal above a vertical wand; House and Patronus are separate side-by-side identities. | Reordered the real profile to match that composition without copying original art, branding, or point values. |
| Onboarding, duel, devices | The studio and official help describe intended paths. Publisher listing comps show selected onboarding/profile and duel moments, not all runtime states. | Keep the documented ReCaster behavior and report unverified layouts. |

References: [studio case study](https://www.storyarcinc.com/harrypotter), [Android listing archive index](https://chrome-stats.com/d/com.wb.goog.magiccasterwand), [official setup sequence](https://checkout.harrypottermagiccasterwand.com/pages/set-up-your-magic-caster-wand), [official Android casting help](https://checkout.harrypottermagiccasterwand.com/pages/cast-spells-with-the-magic-caster-wand). No archive images are included in source or APK. Exact fonts, art, timing, undocumented menus and hardware state are not claimed to match.

## Extending the known design to undocumented screens

Use the original retail and studio images as a design grammar, not as a claim that an unseen screen looked a particular way. The Spellbook shows tall illustration, a short serif title, and a clear foreground action. The Wizard screen shows small labels, minimal lines, a prominent wand, and an unobtrusive status. Apply those patterns before adding decoration.

- **Home (inferred):** one featured painting and one primary study or lesson action. Its caption follows the real spell you last cast. Chapter shortcuts are illustrated in the Spellbook's visual treatment without losing Devices, Duelling Club, or More tools.
- **Settings (inferred):** the original Wizard screen's quieter heading and hairline rules, without an extra cover image. Order real controls by use: spell effects first, then wand colors, setup and media tools, and finally reset/about. Nothing changes the default, saved value, or activation policy for a setting.
- **Other undocumented variants:** keep error, permission, offline, and progress text legible and distinguish state with words rather than color alone. Use the same typography and restrained controls, but do not remove recovery actions to mimic a marketing screenshot.

Status: compositions and hierarchy inferred from public references. No original publisher images, logos, fonts, or clips are bundled by this change.
