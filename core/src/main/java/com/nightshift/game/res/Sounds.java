package com.nightshift.game.res;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Random;

/**
 * All sounds and the music. The sound effects, like the pictures in {@link Art}, are not files from somewhere:
 * they are computed here from sine waves and noise (see synth). The game itself plays ready WAV files from
 * assets/sfx: a browser can't write files, so they are made once with {@code ./gradlew bakeSounds}.
 * The music is four guitar tracks from Pixabay (assets/music, see assets/README.txt), played one after another:
 * a few seconds before a track ends the next one starts quietly and grows louder while the old one fades away.
 */
public final class Sounds implements Disposable {
    // DESK — звонок на прилавке: покупатель подошёл к кассе
    public enum Sfx { BELL, REGISTER, COFFEE, BOX, SPLASH, CLEAN, TRUCK, CLICK, BUY, TALK, DESK }

    private static final int RATE = 22050;                       // сэмплов в секунду: для простых звуков хватает
    private static final float MUSIC_VOLUME = 0.35f;

    /** The tracks in assets/music and when each one goes quiet, in seconds (measured; the files end later, with silence). */
    private static final String[] TRACKS = {"coffee-shop.mp3", "calm-guitar.mp3", "guitar-music.mp3", "acoustic-guitar.mp3"};
    private static final float[] TRACK_ENDS = {121.5f, 133.3f, 128.2f, 76.3f};
    /** How long one track fades into the next, in seconds. */
    private static final float CROSSFADE = 5f;

    private final Sound[] sounds = new Sound[Sfx.values().length];
    /** The track playing now, and the next one while they overlap (otherwise null). */
    private Music music, nextMusic;
    private int track, nextTrack;
    /** How far the crossfade has gone: from 0 (only the old track is heard) to 1 (only the new one). */
    private float fade;
    private boolean enabled;
    /** Quiet for now (hidden tab, an ad), whatever the sound setting says. */
    private boolean suspended;

    public Sounds(boolean enabled) {
        this.enabled = enabled;
        try {
            for (Sfx sfx : Sfx.values()) sounds[sfx.ordinal()] = Gdx.audio.newSound(Gdx.files.internal(file(sfx)));
        } catch (Exception e) {
            // без звука игра всё равно игра: если звук не завёлся, просто играем молча
            Gdx.app.error("Sounds", "Sound is off: " + e.getMessage());
        }
        // каждый запуск начинаем с другого трека, чтобы музыка не надоедала
        track = MathUtils.random(TRACKS.length - 1);
        music = load(track);
        if (music != null) {
            music.setVolume(MUSIC_VOLUME);
            if (enabled) music.play();
        }
    }

    /** Called every frame: starts the next track near the end of this one and blends them. */
    public void update(float delta) {
        if (!enabled || suspended || music == null) return;
        if (nextMusic == null) {
            // трек вдруг кончился раньше (например, телефон «съел» часть позиции) — сразу следующий
            boolean ended = !music.isPlaying();
            if (ended || music.getPosition() >= TRACK_ENDS[track] - CROSSFADE) {
                nextTrack = (track + 1) % TRACKS.length;
                nextMusic = load(nextTrack);
                if (nextMusic == null) return;
                nextMusic.setVolume(0);
                nextMusic.play();
                fade = ended ? 1 : 0;
            }
            return;
        }
        fade = Math.min(1, fade + delta / CROSSFADE);
        // громкость меняем по синусу, а не по прямой: так на середине перехода нет «провала»
        music.setVolume(MUSIC_VOLUME * MathUtils.cos(fade * MathUtils.HALF_PI));
        nextMusic.setVolume(MUSIC_VOLUME * MathUtils.sin(fade * MathUtils.HALF_PI));
        if (fade >= 1) {
            music.dispose();                                    // старый трек больше не нужен — освобождаем память
            music = nextMusic;
            track = nextTrack;
            nextMusic = null;
        }
    }

    private static Music load(int track) {
        try {
            return Gdx.audio.newMusic(Gdx.files.internal("music/" + TRACKS[track]));
        } catch (Exception e) {
            Gdx.app.error("Sounds", "No music " + TRACKS[track] + ": " + e.getMessage());
            return null;
        }
    }

    public void play(Sfx sfx) {
        Sound sound = sounds[sfx.ordinal()];
        if (enabled && !suspended && sound != null) sound.play(0.6f);
    }

    /**
     * Quiet for a while, without touching the player's sound setting: the browser tab is hidden or an ad is on.
     * Yandex Games requires the game to be silent then.
     */
    public void suspend() {
        suspended = true;
        for (Music m : new Music[]{music, nextMusic}) if (m != null) m.pause();
    }

    /** The sound comes back (if the player has it on). */
    public void unsuspend() {
        if (!suspended) return;
        suspended = false;
        if (!enabled) return;
        for (Music m : new Music[]{music, nextMusic}) if (m != null) m.play();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        for (Music m : new Music[]{music, nextMusic}) {
            if (m == null) continue;
            if (enabled && !suspended) m.play();
            else m.pause();
        }
    }

    // ---------------------------------------------------------------- sound effects

    private static float[] synth(Sfx sfx) {
        float[] out;
        switch (sfx) {
            case BELL:          // колокольчик на двери: динь-дон
                out = buffer(1.3f);
                bell(out, 0f, 1318.5f, 0.9f, 0.35f);
                bell(out, 0.22f, 987.8f, 1f, 0.35f);
                return out;
            case DESK:          // настольный звонок «дзынь»: один короткий высокий удар, тише дверного колокольчика
                out = buffer(0.6f);
                noise(out, 0f, 0.01f, 0.15f, 0.2f);                    // щелчок по кнопке звонка
                bell(out, 0.005f, 2349.3f, 0.35f, 0.18f);
                return out;
            case REGISTER:      // касса: щелчок ящика и звон
                out = buffer(0.7f);
                noise(out, 0f, 0.06f, 0.35f, 0.5f);
                bell(out, 0.05f, 2093f, 0.4f, 0.25f);
                bell(out, 0.13f, 2637f, 0.5f, 0.25f);
                return out;
            case COFFEE:        // кофемашина: булькающий шум
                out = buffer(1.1f);
                Random random = new Random(7);
                float low = 0;
                for (int i = 0; i < out.length; i++) {
                    float t = (float) i / RATE;
                    low += (random.nextFloat() * 2 - 1 - low) * 0.08f;
                    float bubbles = 0.5f + 0.5f * MathUtils.sin(MathUtils.PI2 * 9 * t);
                    out[i] += low * bubbles * bubbles * 0.9f * fade(t, 1.1f, 0.1f);
                }
                return out;
            case BOX:           // коробка: глухой стук
                out = buffer(0.25f);
                tone(out, 0f, 0.2f, 90f, 0.7f, 0.05f);
                noise(out, 0f, 0.05f, 0.25f, 0.3f);
                return out;
            case SPLASH:        // упало и разбилось
                out = buffer(0.45f);
                noise(out, 0f, 0.4f, 0.45f, 0.25f);
                tone(out, 0.02f, 0.15f, 300f, 0.2f, 0.05f);
                return out;
            case CLEAN:         // шварк шваброй
                out = buffer(0.35f);
                swish(out, 0f, 0.3f, 0.35f);
                return out;
            case TRUCK:         // гудок машины: два коротких «бип-бип»
                out = buffer(0.9f);
                horn(out, 0f, 0.25f);
                horn(out, 0.4f, 0.35f);
                return out;
            case CLICK:         // кнопка меню
                out = buffer(0.06f);
                tone(out, 0f, 0.05f, 1200f, 0.3f, 0.015f);
                return out;
            case BUY:           // покупка: весёлая восходящая мелодия
                out = buffer(0.6f);
                float[] notes = {523.3f, 659.3f, 784f, 1046.5f};
                for (int i = 0; i < notes.length; i++) tone(out, i * 0.07f, 0.3f, notes[i], 0.25f, 0.1f);
                return out;
            case TALK:          // «бормотание» гостя: несколько коротких слогов
                out = buffer(0.5f);
                Random syllables = new Random(3);
                for (int i = 0; i < 6; i++) tone(out, i * 0.075f, 0.06f, 330 + syllables.nextInt(250), 0.22f, 0.03f);
                return out;
            default:
                return buffer(0.01f);
        }
    }

    // ---------------------------------------------------------------- building blocks

    private static float[] buffer(float seconds) {
        return new float[(int) (seconds * RATE)];
    }

    /** A plucked note: a sine with its octave, a quick start and a fading tail of {@code decay} seconds. */
    private static void tone(float[] out, float start, float length, float freq, float volume, float decay) {
        int from = (int) (start * RATE);
        for (int i = 0; i < length * RATE && from + i < out.length; i++) {
            float t = (float) i / RATE;
            float wave = MathUtils.sin(MathUtils.PI2 * freq * t) + 0.3f * MathUtils.sin(MathUtils.PI2 * 2 * freq * t);
            float envelope = Math.min(1, t / 0.005f) * (float) Math.exp(-t / decay) * fade(t, length, 0.01f);
            out[from + i] += wave * envelope * volume;
        }
    }

    /** A bell: a pure tone with an off-key overtone, ringing out for about {@code ring} seconds. */
    private static void bell(float[] out, float start, float freq, float ring, float volume) {
        int from = (int) (start * RATE);
        for (int i = 0; from + i < out.length; i++) {
            float t = (float) i / RATE;
            float wave = MathUtils.sin(MathUtils.PI2 * freq * t) + 0.4f * MathUtils.sin(MathUtils.PI2 * 2.76f * freq * t);
            out[from + i] += wave * (float) Math.exp(-3 * t / ring) * Math.min(1, t / 0.002f) * volume;
        }
    }

    /** Noise that fades out; {@code smooth} from 0 to 1 makes it duller (lower). */
    private static void noise(float[] out, float start, float length, float volume, float smooth) {
        Random random = new Random(11);
        int from = (int) (start * RATE);
        float value = 0;
        for (int i = 0; i < length * RATE && from + i < out.length; i++) {
            float t = (float) i / RATE;
            value += (random.nextFloat() * 2 - 1 - value) * (1 - smooth);
            out[from + i] += value * (1 - t / length) * volume;
        }
    }

    /** Noise that rises and falls: a swish. */
    private static void swish(float[] out, float start, float length, float volume) {
        Random random = new Random(5);
        int from = (int) (start * RATE);
        float last = 0;
        for (int i = 0; i < length * RATE && from + i < out.length; i++) {
            float t = (float) i / RATE, white = random.nextFloat() * 2 - 1;
            out[from + i] += (white - last) * MathUtils.sin(MathUtils.PI * t / length) * volume;   // разность — «шипящий» высокий шум
            last = white;
        }
    }

    /** A car horn: two buzzing tones at once. */
    private static void horn(float[] out, float start, float length) {
        int from = (int) (start * RATE);
        for (int i = 0; i < length * RATE && from + i < out.length; i++) {
            float t = (float) i / RATE, wave = 0;
            for (int h = 1; h <= 7; h += 2) {                       // нечётные гармоники — «квадратный», гудящий звук
                wave += MathUtils.sin(MathUtils.PI2 * 233f * h * t) / h + MathUtils.sin(MathUtils.PI2 * 294f * h * t) / h;
            }
            out[from + i] += wave * 0.12f * fade(t, length, 0.02f);
        }
    }

    /** 1 in the middle, going to 0 at the very start and end, so a sound never starts or stops with a click. */
    private static float fade(float t, float length, float edge) {
        return Math.min(1, Math.min(t / edge, (length - t) / edge));
    }

    /** Where the ready sound lies in assets, e.g. "sfx/bell.wav". */
    public static String file(Sfx sfx) {
        return "sfx/" + sfx.name().toLowerCase(Locale.ROOT) + ".wav";
    }

    /**
     * The sound as a 16-bit mono WAV file. The game doesn't call this: the files are made once by
     * {@code ./gradlew bakeSounds} (see lwjgl3 SoundBaker) and put into assets/sfx, because a browser
     * cannot write files. Change a sound in synth() — run bakeSounds again.
     */
    public static byte[] wav(Sfx sfx) {
        float[] samples = synth(sfx);
        int dataSize = samples.length * 2;
        ByteBuffer bytes = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN);
        bytes.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + dataSize);
        bytes.put("WAVE".getBytes(StandardCharsets.US_ASCII));
        bytes.put("fmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16)
            .putShort((short) 1).putShort((short) 1)            // PCM, один канал
            .putInt(RATE).putInt(RATE * 2)                      // частота, байт в секунду
            .putShort((short) 2).putShort((short) 16);          // байт на сэмпл, бит на сэмпл
        bytes.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(dataSize);
        for (float v : samples) bytes.putShort((short) (MathUtils.clamp(v, -1f, 1f) * 32767));
        return bytes.array();
    }

    @Override
    public void dispose() {
        for (Sound sound : sounds) if (sound != null) sound.dispose();
        if (music != null) music.dispose();
        if (nextMusic != null) nextMusic.dispose();
    }
}
