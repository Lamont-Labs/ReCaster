# Original Magic Caster Wand functions: verification ledger

This is an offline, unofficial reconstruction. “Implemented” means code exists and has the stated evidence, not that original hosted services or hardware have been exhaustively verified.

| Original function | ReCaster status |
| --- | --- |
| Wand onboarding, House choice, profile and Patronus | Offline local profile, visual House picker and spirit selection. Manufacturer account and Fan Club synchronization are not restored. |
| Spellbook, spell gestures and physical practice | 61 painted spell entries with local movement studies. Bundled reference vs. suggested gesture is disclosed. The wand may report native spell matches; device-by-device behavior still needs physical testing. |
| Points, spell mastery, badges and unlocking | Local practice points and badges already work but use ReCaster estimates. The [official progression guide](https://checkout.harrypottermagiccasterwand.com/pages/earn-points-and-level-up) documents 5/10/20-cast tiers, 10 points per learning cast, mastery bonuses and an initial 46-level path. The complete per-spell, bonus and level table is not verified; do not represent estimated values as the original. |
| Wand and presentation-box lighting, sound and haptics | Bluetooth pairing, recognizable firmware effects and optional local media exist. Physical wand and box behavior, exact per-spell effects and any undocumented haptic patterns remain unverified. Do not change firmware in pursuit of parity. |
| Spell audiovisual feedback | Local spell illustrations, sound cues and optional media playback are available; proprietary original media is not packaged. Exact scene and audio sequences remain a gap. |
| Smart lights, TV and speaker effects | ReCaster's local preview and opt-in Home Assistant light hook are available. Original vendor-specific device discovery, TV routing, direct speaker integration and exact multi-device scenes are not restored here. |
| [Two-phone Duelling Club](https://checkout.harrypottermagiccasterwand.com/pages/magic-caster-wand-duelling) | Local IPv4 Wi-Fi host/join mode, private invite, host acceptance, both-ready state, up to five rounds and first to three wins, rematch/end. Preserves the separate one-phone modes. The on-device route is covered by release smoke; authenticated traffic and scoring rules have JVM coverage. A two-physical-phone and two-wand trial is still required. |
| Original account and service integrations | No WB account, backend dependency, account data import, cross-app compatibility or original family/account controls are implied. Offline profiles and explicit, foreground local duels replace those dependencies where applicable. |

## Two-phone duel details

Install the same supported ReCaster version on both Android phones. Connect both to a private IPv4 Wi-Fi network that permits device-to-device traffic, pair one wand per phone, and cast at least one shared spell so both phones observe the firmware event. Open **Duelling Club → Duel with a friend on Wi-Fi**. Host a duel, share the private invite, join on the other phone, accept on the host, and choose **I’m ready** on both phones.

Only an invite holder can authenticate. The socket binds to the chosen private Wi-Fi address, rejects other subnets, accepts a single peer, does not advertise to the network, and is closed when leaving the app’s duel route. The unaccepted host lobby has a 120-second limit, with a 45-second background grace solely to share its invite. Signed sequence-checked frames have integrity, not confidentiality; no identity, wand address, cloud account or personal profile is transmitted. Use a trusted private network and a trusted friend. This is not compatible with the original WB application.

The host chooses spells from firmware names seen by both phones and resolves the first eligible correct event it receives. Displays use short receive-relative countdowns; this is intended for normal LAN latency, not competition-grade time synchronization. Timed-out rounds award neither player; a match without three wins after five rounds has no winner. Original duel-specific XP integration and network discovery are not claimed.
