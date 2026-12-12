Bundled community wand-light effects

Source repository: https://github.com/eigger/hass-magic-caster-wand
Pinned source commit: 1f3166fa19cbf79fbe7dbd2316fe0637bc927a44
Source file: custom_components/magic_caster_wand/mcw_ble/spells.py
License: MIT; see LICENSE.txt.

The packaged JSON contains 60 community-created wand-light patterns matched to
ReCaster's built-in spell names. They are not official Magic Caster Wand app
assets and have not been physically verified with this wand. No haptic command
is sent: upstream buzz instructions were converted to delays for timing only.

The app uses these defaults automatically. User-imported spellbooks override
the bundled effect for a matching spell. Clearing imported files does not remove
these bundled defaults.
