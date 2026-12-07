package jsymbolic2.verticalSonority;

import org.junit.Test;

import jsymbolic2.features.verticalintervals.VerticalIntervalHistogramFeature;
import jsymbolic2.features.verticalintervals.VerticalUnisonsFeature;
import jsymbolic2.features.verticalintervals.WrappedVerticalIntervalHistogramFeature;
import jsymbolic2.featureutils.MIDIFeatureExtractor;
import jsymbolic2.processing.MIDIIntermediateRepresentations;

import static org.junit.Assert.*;

import java.io.File;

import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequence;

/**
 * Created by J-Teunen on 12/03/26.
 */
public class VerticalSonorityRepresentationTest {
    @Test
    public void SonorityNoteOff() throws Exception {
        File note_off_midi = new File("./test/jsymbolic2/verticalSonority/resources/test_sonority_note_off.mid");
        Sequence note_off_seq = MidiSystem.getSequence(note_off_midi);
        MIDIIntermediateRepresentations note_off_rep = new MIDIIntermediateRepresentations(note_off_seq);

        int[][] actual_sons = note_off_rep.unique_vertical_sonorities_chromatic_compound;

        int[][] expected_sons = new int[][]{
            new int[]{43, 7, 24, -1, -1, -1},
            new int[]{43, 24, -1, -1, -1, -1},
            new int[]{43, 9, 24, -1, -1, -1}};

        for (int i = 0; i<expected_sons.length; i++){
            assertTrue(i < actual_sons.length);
            assertArrayEquals(expected_sons[i], actual_sons[i]);
        }
    }

}