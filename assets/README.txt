NightShift has almost no files from elsewhere, on purpose.

All pictures are painted pixel by pixel in code (core/.../Art.java),
and all sound effects are synthesized in code (core/.../Sounds.java).

The exceptions are the font and the music:

  fonts/unifont.otf - GNU Unifont 18.0.01 (https://unifoundry.com/unifont/),
  used under the SIL Open Font License 1.1 (fonts/unifont-OFL-1.1.txt;
  details in fonts/unifont-COPYING.txt). It has every letter the game's languages need
  (Russian, English and Turkish: Cyrillic and Latin with ş, ğ, ı, İ).

  music/ - four tracks from Pixabay, used under the Pixabay Content License
  (https://pixabay.com/service/license-summary/):
    coffee-shop.mp3     - "Coffee Shop" by VelarioMusic
    calm-guitar.mp3     - "Calm Guitar" by AvelineMusic
    guitar-music.mp3    - "Guitar Music" by kiravale (pixabay.com/music/folk-guitar-music-593674/)
    acoustic-guitar.mp3 - "Acoustic Guitar" by echoes_of_lumen (pixabay.com/music/instrumental-acoustic-guitar-584896/)
  The tracks are "Content ID Registered": a YouTube video of the game may get
  a claim, which is cleared by showing the Pixabay license.

i18n/ holds the texts of the game: menus and hints in strings.properties (English),
strings_ru.properties and strings_tr.properties; the story is written in Russian in the code,
and story_en.txt / story_tr.txt hold its translation, line by line.
