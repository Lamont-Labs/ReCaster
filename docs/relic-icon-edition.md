# ReCaster Relic Edition

Build 32 supersedes the flat Insignia artwork shown during Build 31. The owner wanted a materially different visual treatment, not a larger export of the same line drawings.

- Navigation, device tabs and equipment, the trophy, Patronus and all four House emblems now use separately authored gilded/enamel artwork. Sixteen transparent offline WebP masters are independently trimmed so empty pixels do not shrink the silhouette. The dock displays them at 40–44 dp; the four House artifacts are sized for recognition without relying on their colors.
- Tiny utilities (clear, back, look up, lock and the connection states) deliberately retain recognizable symbols instead of cramming an illustration into a 17–24 dp target. They use thicker strokes, metal highlights and textual labels for states.
- The launcher is a separate full-color astronomical medallion image inside the standard adaptive icon, with a softly feathered edge, 17 dp inset and a dedicated white vector layer for Android themed launchers. The maintained adaptive background handles OS masks and parallax.
- Original artwork was generated for ReCaster, isolated and normalized for device use. The controls' labels, selection state and touch handling come from the existing application. Existing behavior and public package/signing identity are unchanged.

Signed acceptance captures the installed launcher art in Android App info, House chooser, device tabs, dock and wizard profile. Android 13 theme support is verified from the resource contract unless a compatible device is explicitly tested.
