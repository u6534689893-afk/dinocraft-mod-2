DINOCRAFT - Forge 1.20.1 + GeckoLib 4  (kompletny projekt: kod + modele + tekstury + animacje + dzwieki)
===========================================================================================

DINOZAURY: T-Rex, Brachiosaurus, Triceratops, Velociraptor, Utahraptor, Indominus Rex

CO JEST W ŚRODKU
  src/main/java/...                       kod modu (encje, AI, rejestry, rendery, spawn)
  src/main/resources/assets/dinocraft/
      geo/*.geo.json                      6 modeli GeckoLib (format 1.12.0)
      textures/entity/*.png               6 tekstur (128x128 lub 256x256)
      animations/*.animation.json         animacje: idle/walk/run/attack/roar (zalezy od dinozaura)
      sounds/entity/*.ogg + sounds.json   26 dzwiekow
      lang/en_us.json, pl_pl.json         nazwy
  src/main/resources/data/.../biome_modifier/*.json   naturalny spawn (rowniny, sawanna, dzungla)
  tools/                                  skrypty Pythona, ktore wygenerowaly modele/tekstury/animacje/dzwieki
  podglad/podglad_modeli.png              podglad sylwetek modeli (z boku i z przodu)

JAK ZBUDOWAC PLIK .JAR  (wymaga internetu przy pierwszym uruchomieniu)
  1. Zainstaluj JDK 17 (np. Temurin 17) i upewnij sie, ze "java -version" pokazuje 17.
  2. Pobierz Forge MDK dla 1.20.1 (wersja 47.3.0) ze strony files.minecraftforge.net.
     Z rozpakowanego MDK skopiuj do TEGO folderu (obok build.gradle):
        gradlew, gradlew.bat oraz caly folder gradle/
  3. W tym folderze uruchom:
        Windows:      gradlew.bat build
        Linux/macOS:  ./gradlew build
     Pierwsze budowanie trwa kilka minut (pobiera Minecraft, Forge i GeckoLib).
  4. Gotowy mod:  build/libs/dinocraft-1.0.0.jar
  Test bez instalacji:  gradlew runClient

JAK ZAINSTALOWAC W TLAUNCHERZE
  1. W TLauncherze wybierz wersje "Forge 1.20.1" (47.x) i uruchom gre raz.
  2. Do folderu .minecraft/mods skopiuj:
        build/libs/dinocraft-1.0.0.jar
        geckolib-forge-1.20.1-4.4.9.jar   (GeckoLib 4.4.x dla 1.20.1, np. z CurseForge/Modrinth)
  3. Uruchom gre. Jajka przyzywajace sa w zakladce kreatywnej "DinoCraft".

PRZYDATNE KOMENDY W GRZE
  /summon dinocraft:trex            /summon dinocraft:brachiosaurus   /summon dinocraft:triceratops
  /summon dinocraft:velociraptor    /summon dinocraft:utahraptor      /summon dinocraft:indominus_rex
  Oswajanie: Brachiosaurus - snop siana (blok), potem siodlo i PPM; Velociraptor - surowe mieso.

GENEROWANIE ASSETOW OD NOWA (opcjonalnie)
  pip install pillow numpy scipy       (oraz ffmpeg w PATH do dzwiekow .ogg)
  python tools/generate_models_textures_animations.py
  python tools/generate_sounds.py
  Parametry wymiarow dinozaurow sa na gorze pliku generate_models_textures_animations.py (REX, VELO, UTAH, TRIC, BRACH).

ZNANE OGRANICZENIA
  - Kod nie byl kompilowany w srodowisku, w ktorym powstal (brak internetu). Jesli gradlew zglosi blad, wklej go do rozmowy.
  - Modele sa generowane proceduralnie z szescianow (stylizowane, blokowe), a nie rzezbione recznie. Daja sie otworzyc
    i dopracowac w Blockbench (File > Open Model, format Bedrock/GeckoLib), a potem podmienic pliki w geo/.
  - Kierunek obrotow w animacjach przyjeto wg konwencji Bedrock/GeckoLib. Gdyby jakis ruch wygladal "odwrocony",
    odwroc znak odpowiedniej wartosci rotacji w pliku animacji.
  - Dzwieki sa syntetyczne (nie nagrania prawdziwych zwierzat).

NAJPROSTSZA DROGA (bez instalowania Javy i Forge): budowanie w chmurze na GitHubie
  1. Zaloz darmowe konto na github.com i utworz nowe repozytorium (New repository).
  2. Wejdz w "uploading an existing file" i przeciagnij tam CALA ZAWARTOSC folderu dinocraft
     (razem z ukrytym folderem .github), potem "Commit changes".
  3. Wejdz w zakladke "Actions" - po ok. 5 minutach build sie skonczy (zielony znaczek).
  4. Kliknij ostatni przebieg i na dole pobierz "dinocraft-jar" (zip z plikiem dinocraft-1.0.0.jar).
  5. Plik .jar + GeckoLib 4.4.x wrzuc do .minecraft/mods (patrz wyzej).
