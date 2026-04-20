package game2D;

import javax.sound.midi.*;

/**
 * MidiPlayer - plays MIDI background music using the Java MIDI sequencer.
 * Supports play, stop, loop, and volume control.
 *
 * @author Assignment
 */
public class MidiPlayer {

    /** The MIDI sequencer used for playback. */
    private Sequencer sequencer;

    /** Whether the MIDI is currently playing. */
    private boolean playing = false;

    /**
     * Loads a MIDI file ready for playback.
     *
     * @param filename Path to the .mid file.
     */
    public void load(String filename) {
        try {
            sequencer = MidiSystem.getSequencer();
            sequencer.open();
            Sequence seq = MidiSystem.getSequence(new java.io.File(filename));
            sequencer.setSequence(seq);
        } catch (Exception e) {
            System.err.println("MIDI load failed: " + filename + " - " + e.getMessage());
            sequencer = null;
        }
    }

    /**
     * Starts playing the loaded MIDI sequence.
     *
     * @param loop If true, the sequence loops indefinitely.
     */
    public void play(boolean loop) {
        if (sequencer == null || !sequencer.isOpen()) return;
        if (loop) {
            sequencer.setLoopCount(Sequencer.LOOP_CONTINUOUSLY);
        } else {
            sequencer.setLoopCount(0);
        }
        sequencer.start();
        playing = true;
    }

    /**
     * Stops MIDI playback and rewinds to the beginning.
     */
    public void stop() {
        if (sequencer != null && sequencer.isRunning()) {
            sequencer.stop();
            sequencer.setMicrosecondPosition(0);
        }
        playing = false;
    }

    /**
     * Pauses MIDI playback at the current position.
     */
    public void pause() {
        if (sequencer != null && sequencer.isRunning()) {
            sequencer.stop();
            playing = false;
        }
    }

    /**
     * Resumes playback from the paused position.
     */
    public void resume() {
        if (sequencer != null && !sequencer.isRunning()) {
            sequencer.start();
            playing = true;
        }
    }

    /**
     * Sets the playback volume (0.0 = silent, 1.0 = full).
     * Uses a MIDI control-change message on all channels.
     *
     * @param volume Volume level between 0.0 and 1.0.
     */
    public void setVolume(float volume) {
        if (sequencer == null) return;
        try {
            Synthesizer synth = MidiSystem.getSynthesizer();
            synth.open();
            MidiChannel[] channels = synth.getChannels();
            int vol = (int)(volume * 127);
            for (MidiChannel ch : channels) {
                if (ch != null) ch.controlChange(7, vol);
            }
        } catch (Exception e) {
            System.err.println("MIDI volume error: " + e.getMessage());
        }
    }

    /** @return true if MIDI is currently playing */
    public boolean isPlaying() { return playing; }

    /**
     * Releases MIDI resources. Should be called when the game exits.
     */
    public void close() {
        if (sequencer != null) {
            sequencer.stop();
            sequencer.close();
        }
    }
}
