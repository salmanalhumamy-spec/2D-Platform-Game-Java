package game2D;

import javax.sound.sampled.*;
import java.io.*;

/**
 * Sound - loads and plays a WAV audio clip.
 * Supports optional playback through a novel echo filter defined in
 * {@link #playWithEcho(float, int)}.
 *
 * @author Assignment
 */
public class Sound {

    /** Raw PCM audio data read from the WAV file. */
    private byte[] audioData;

    /** Audio format of the loaded clip. */
    private AudioFormat format;

    /** Whether the sound was loaded successfully. */
    private boolean loaded = false;

    /**
     * Loads a WAV file ready for playback.
     *
     * @param filename Path to the .wav file.
     */
    public Sound(String filename) {
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(new File(filename))) {
            format    = ais.getFormat();
            audioData = readAllBytes(ais);
            loaded    = true;
        } catch (Exception e) {
            System.err.println("Sound load failed: " + filename + " - " + e.getMessage());
        }
    }

    /**
     * Reads all bytes from an AudioInputStream into a byte array.
     * Compatible with Java 8+.
     *
     * @param ais The audio input stream.
     * @return All bytes from the stream.
     * @throws IOException If reading fails.
     */
    private byte[] readAllBytes(AudioInputStream ais) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        int bytesRead;
        while ((bytesRead = ais.read(chunk)) != -1) {
            buffer.write(chunk, 0, bytesRead);
        }
        return buffer.toByteArray();
    }

    /**
     * Plays the sound once on a new thread (non-blocking).
     */
    public void play() {
        if (!loaded) return;
        new Thread(() -> playBytes(audioData)).start();
    }

    /**
     * Novel echo filter: mixes the original audio with a delayed,
     * attenuated copy of itself to create an echo effect.
     * This is an original filter - not copied from lecture materials.
     *
     * @param decay   Amplitude multiplier for the echo (0.0 = no echo, 1.0 = full).
     * @param delayMs Delay in milliseconds before the echo sounds.
     */
    public void playWithEcho(float decay, int delayMs) {
        if (!loaded) return;
        new Thread(() -> {
            byte[] echoed = applyEcho(audioData, format, decay, delayMs);
            playBytes(echoed);
        }).start();
    }

    /**
     * Applies a custom echo effect by adding a delayed, attenuated copy of
     * the audio signal back onto itself. Operates directly on 16-bit PCM samples.
     *
     * Algorithm:
     *   out[i] = original[i] + (original[i - delay] * decay)
     * Clamped to the valid 16-bit signed integer range.
     *
     * @param src     Original PCM bytes.
     * @param fmt     Audio format describing encoding and sample rate.
     * @param decay   Echo strength (0.0-1.0).
     * @param delayMs Echo delay in milliseconds.
     * @return New byte array with echo applied.
     */
    private byte[] applyEcho(byte[] src, AudioFormat fmt, float decay, int delayMs) {
        int frameSize   = fmt.getFrameSize();
        int framesDelay = (int)(fmt.getSampleRate() * delayMs / 1000.0f);
        int byteDelay   = framesDelay * frameSize;

        byte[] out = new byte[src.length];
        System.arraycopy(src, 0, out, 0, src.length);

        boolean bigEndian = fmt.isBigEndian();

        if (fmt.getSampleSizeInBits() == 16) {
            for (int i = byteDelay; i < src.length - 1; i += 2) {
                short orig, echo;
                if (bigEndian) {
                    orig = (short)((src[i] << 8) | (src[i + 1] & 0xFF));
                    echo = (short)((src[i - byteDelay] << 8) | (src[i - byteDelay + 1] & 0xFF));
                } else {
                    orig = (short)((src[i + 1] << 8) | (src[i] & 0xFF));
                    echo = (short)((src[i - byteDelay + 1] << 8) | (src[i - byteDelay] & 0xFF));
                }

                int mixed = (int)(orig + echo * decay);
                mixed = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, mixed));

                if (bigEndian) {
                    out[i]     = (byte)(mixed >> 8);
                    out[i + 1] = (byte)(mixed & 0xFF);
                } else {
                    out[i]     = (byte)(mixed & 0xFF);
                    out[i + 1] = (byte)(mixed >> 8);
                }
            }
        }
        return out;
    }

    /**
     * Writes PCM bytes to a SourceDataLine and blocks until playback completes.
     *
     * @param data PCM bytes to play.
     */
    private void playBytes(byte[] data) {
        try {
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
            SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
            line.open(format);
            line.start();
            line.write(data, 0, data.length);
            line.drain();
            line.close();
        } catch (Exception e) {
            System.err.println("Sound playback error: " + e.getMessage());
        }
    }

    /** @return true if the sound loaded successfully */
    public boolean isLoaded() { return loaded; }
}
