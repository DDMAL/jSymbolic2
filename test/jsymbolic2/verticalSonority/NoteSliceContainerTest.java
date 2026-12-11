package jsymbolic2.verticalSonority;

import org.junit.Test;

import jsymbolic2.featureutils.CollectedNoteInfo;
import jsymbolic2.featureutils.NoteInfo;
import jsymbolic2.featureutils.NoteSliceContainer;

import static org.junit.Assert.*;

import java.io.File;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

import javax.sound.midi.MidiSystem;
import javax.sound.midi.Sequence;
import javax.sound.midi.Track;

/**
 * Created by J-Teunen on 12/11/26.
 */
public class NoteSliceContainerTest {
    @Test
    public void testNoteSlices() throws Exception {
        File note_off_midi = new File("./test/jsymbolic2/verticalSonority/resources/test_sonority_note_off.mid");
        Sequence note_off_seq = MidiSystem.getSequence(note_off_midi);

        Track[] tracks = note_off_seq.getTracks();
        CollectedNoteInfo note_off_cni = new CollectedNoteInfo(tracks);

        NoteSliceContainer ns_con = new NoteSliceContainer(
            note_off_seq, tracks, note_off_cni,
            .125, false, true, .125);

        LinkedList<LinkedList<Integer>> all_note_slices = ns_con.getAllNoteSlices();
        LinkedList<LinkedList<Integer>> note_on_slices = ns_con.getNoteOnsetSlices();
        LinkedList<LinkedList<Integer>> note_on_slices_with_dupes = ns_con.getNoteOnsetSlicesDuplicatePitchesIncluded();
        LinkedList<LinkedList<Integer>> note_on_slices_only_new = ns_con.getNoteOnsetSlicesOnlyNewOnsets();

        // System.out.println(all_note_slices.toString());
        // System.out.println(note_on_slices.toString());
        // System.out.println(note_on_slices_with_dupes.toString());
        // System.out.println(note_on_slices_only_new.toString());

        LinkedList<LinkedList<Integer>> all_note_slices_expected = new LinkedList<>(Arrays.asList(
            new LinkedList<>(Arrays.asList(43, 50, 67)),
            new LinkedList<>(Arrays.asList(43, 67)),
            new LinkedList<>(Arrays.asList(43, 52, 67)),
            new LinkedList<>(Arrays.asList(43, 67))
        ));

        LinkedList<LinkedList<Integer>> note_on_slices_expected = new LinkedList<>(List.of(
            new LinkedList<>(List.of(43, 50, 67)),
            new LinkedList<>(List.of(43, 52, 67))
        ));

        LinkedList<LinkedList<Integer>> note_on_slices_with_dupes_expected = new LinkedList<>(List.of(
            new LinkedList<>(List.of(43, 50, 67)),
            new LinkedList<>(List.of(43, 52, 67))
        ));

        LinkedList<LinkedList<Integer>> note_on_slices_only_new_expected = new LinkedList<>(List.of(
            new LinkedList<>(List.of(43, 50, 67)),
            new LinkedList<>(List.of(52))
        ));

        // Assert all note slices are equal to their expected values
        assertEquals(all_note_slices_expected, all_note_slices);
        assertEquals(note_on_slices_expected, note_on_slices);
        assertEquals(note_on_slices_with_dupes_expected, note_on_slices_with_dupes);
        assertEquals(note_on_slices_only_new_expected, note_on_slices_only_new);

        // Assert that no duplicate pitches were found (the test file doesn't have any)
        assertEquals(note_on_slices, note_on_slices_with_dupes);
    }
    
    @Test
    public void testNoteSlicesTnC() throws Exception {
        File note_off_midi = new File("./test/jsymbolic2/verticalSonority/resources/test_sonority_note_off.mid");
        Sequence note_off_seq = MidiSystem.getSequence(note_off_midi);

        Track[] tracks = note_off_seq.getTracks();
        CollectedNoteInfo note_off_cni = new CollectedNoteInfo(tracks);

        NoteSliceContainer ns_con = new NoteSliceContainer(
            note_off_seq, tracks, note_off_cni,
            .125, false, true, .125);

        LinkedList<LinkedList<Integer>>[][] note_on_slices_by_TnC = ns_con.getNoteOnsetSlicesByTrackAndChannel();
        LinkedList<LinkedList<Integer>>[][] note_on_slices_by_TnC_only_new = ns_con.getNoteOnsetSlicesByTrackAndChannelOnlyNewOnsets();
        LinkedList<LinkedList<Integer>>[][] note_on_slices_by_TnC_only_mel = ns_con.getNoteOnsetSlicesByTrackAndChannelMelodicLinesOnly();
        LinkedList<LinkedList<Integer>>[][] note_on_slices_by_TnC_only_mel_with_held_notes = ns_con.getNoteOnsetSlicesByTrackAndChannelMelodicLinesOnlyHeldNotesIncluded();
        LinkedList<LinkedList<Integer>>[][] note_on_slices_by_TnC_only_low = ns_con.getNoteOnsetSlicesByTrackAndChannelLowestPitchesOnly();
        LinkedList<LinkedList<Integer>>[][] note_on_slices_by_TnC_only_low_with_held_notes = ns_con.getNoteOnsetSlicesByTrackAndChannelLowestPitchesOnlyHeldNotesIncluded();
        LinkedList<NoteInfo>[][] mel_notes_by_TnC = ns_con.getMelodicNotesByTrackAndChannel();

        System.out.println(ToStringTnC(note_on_slices_by_TnC));
        System.out.println(ToStringTnC(note_on_slices_by_TnC_only_new));
        System.out.println(ToStringTnC(note_on_slices_by_TnC_only_mel));
        System.out.println(ToStringTnC(note_on_slices_by_TnC_only_mel_with_held_notes));
        System.out.println(ToStringTnC(note_on_slices_by_TnC_only_low));
        System.out.println(ToStringTnC(note_on_slices_by_TnC_only_low_with_held_notes));
        System.out.println(Arrays.deepToString(mel_notes_by_TnC)); // NOTHING ADDED YET TO CHECK

        // Assert thatn The TnC strings are as expected
        assertEquals("[[/], [[[67], [67]], /], [[[50], [52]], /], [[[43], [43]], /]]",
            ToStringTnC(note_on_slices_by_TnC)
        );
        assertEquals("[[/], [[[67], /], /], [[[50], [52]], /], [[[43], /], /]]",
            ToStringTnC(note_on_slices_by_TnC_only_new)
        );
        assertEquals("[[/], [[[67], /], /], [[[50], [52]], /], [[[43], /], /]]",
            ToStringTnC(note_on_slices_by_TnC_only_mel)
        );
        assertEquals("[[/], [[[67], [67]], /], [[[50], [52]], /], [[[43], [43]], /]]",
            ToStringTnC(note_on_slices_by_TnC_only_mel_with_held_notes)
        );
        assertEquals("[[/], [[[67], /], /], [[[50], [52]], /], [[[43], /], /]]",
            ToStringTnC(note_on_slices_by_TnC_only_low)
        );
        assertEquals("[[/], [[[67], [67]], /], [[[50], [52]], /], [[[43], [43]], /]]",
            ToStringTnC(note_on_slices_by_TnC_only_low_with_held_notes)
        );

        // All tracks and channels in the test file have at most 1 note per slice
        // Therefore, all "only low" and "only mel" variables should equal the originals
        assertArrayEquals(note_on_slices_by_TnC, note_on_slices_by_TnC_only_mel_with_held_notes);
        assertArrayEquals(note_on_slices_by_TnC, note_on_slices_by_TnC_only_low_with_held_notes);
        assertArrayEquals(note_on_slices_by_TnC_only_new, note_on_slices_by_TnC_only_mel);
        assertArrayEquals(note_on_slices_by_TnC_only_new, note_on_slices_by_TnC_only_low);
    }
    
    @Test
    public void testNoteSlicesRhythmicValues() throws Exception {
        File note_off_midi = new File("./test/jsymbolic2/verticalSonority/resources/test_sonority_note_off.mid");
        Sequence note_off_seq = MidiSystem.getSequence(note_off_midi);

        Track[] tracks = note_off_seq.getTracks();
        CollectedNoteInfo note_off_cni = new CollectedNoteInfo(tracks);

        NoteSliceContainer ns_con = new NoteSliceContainer(
            note_off_seq, tracks, note_off_cni,
            .125, false, true, .125);

        LinkedList<LinkedList<Double>>[][] rvals_by_TnC_only_mel = ns_con.getRhythmicValueSlicesByTrackAndChannelOnlyMelodicLines();
        LinkedList<Double> smallest_rvals = ns_con.getSmallestRhythmicValueByNoteSlice();

        System.out.println(ToStringTnC(rvals_by_TnC_only_mel));
        System.out.println(smallest_rvals.toString());
    }

    private <T> String ToStringTnC(LinkedList<LinkedList<T>>[][] TnCArray) {
        String[][] to_print = new String[TnCArray.length][];

        for (int i = 0; i < TnCArray.length; i++) {
            to_print[i] = new String[TnCArray[i].length];
            for (int j = 0; j < TnCArray[i].length; j++) {
                to_print[i][j] = TnCArray[i][j].toString().replace("[]", "/");
            }
        }

        return Arrays.deepToString(to_print).replaceAll("(\\[/, /\\]\\s*,?\\s*)+", "/");
    }
}


