package com.nightshift.game.lwjgl3;

import com.nightshift.game.res.Sounds;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Makes the sound effects once and saves them into assets/sfx as WAV files: {@code ./gradlew bakeSounds}.
 * The sounds are computed in Sounds.synth (sine waves and noise, nobody else's recordings). The game reads the
 * ready files, because in a browser (Yandex Games) it can't write them at start-up as it used to.
 */
public final class SoundBaker {
    public static void main(String[] args) throws IOException {
        Path assets = Paths.get(args.length > 0 ? args[0] : "assets");
        for (Sounds.Sfx sfx : Sounds.Sfx.values()) {
            Path file = assets.resolve(Sounds.file(sfx));
            Files.createDirectories(file.getParent());
            Files.write(file, Sounds.wav(sfx));
            System.out.println("baked " + file);
        }
    }
}
