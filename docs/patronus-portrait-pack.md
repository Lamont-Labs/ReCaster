# Patronus wildlife art

Build 27 replaces the vector placeholders with 75 original spectral wildlife paintings. Each form in `SpiritFormCatalog` has a named offline WebP in `app/src/main/assets/patronus`. The art was produced as species-directed neutral-backdrop sheets, then cropped to one animal per file, visually checked against the catalog, and compressed for Android. It does not include original publisher artwork or replace optional imported Patronus videos.

The same portrait is used in the picker, close-up, wizard profile, and optional casting-scene fallback. Thumbnails decode at half resolution on a background thread; enlarged views use the native crop. A bounded cache avoids repeating decode work. Motion in the close-up is a gentle light pass, not a loop of the animal itself.

The catalog test checks one distinct, nonempty WebP per name, with a 3 MiB aggregate budget. Release acceptance opens the actual chooser, opens the Wolf preview, returns to the chooser, and saves screenshots from the signed Android build.
