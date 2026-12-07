package jsymbolic2.featureutils;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import javax.sound.midi.Sequence;
import javax.sound.midi.Track;

/**
 * Objects of this class parse the music they are given at instantiation into
 * note onset slices, and store the results. A note onset slice, in its most
 * basic form, is defined here as a set of pitched notes that start
 * simultaneously, or nearly simultaneously. A new onset slice is created
 * whenever a new pitched note (in any voice) occurs with sufficient rhythmic
 * separation from previous pitched notes. A variety of different slice types
 * are calculated, including ones where notes are grouped from all MIDI tracks
 * and channels, and ones where they are kept segregated, as well as ones where
 * notes being held from previous slices are included in subsequent slices
 * during which they are still sounding, and ones where they are not. There is
 * also a melodic slice type where all notes but the highest are filtered out in
 * each given slice in each given MIDI track and channel. All of these slice
 * types are calculated when an object of this class is instantiated.
 * 
 * There are several different ways to determine whether two notes are
 * sufficiently close enough to fall within the same note onset slice. Although
 * for perfectly rhythmically quantized music and for reasonably long note
 * durations one need only consider notes that are exactly simultaneous when
 * grouping notes into slices, in practice notes that are effectively
 * simultaneous are not necessarily encoded as precisely simultaneous,
 * especially in MIDI files. Grouping notes that occur with a slight rhythmic
 * offset into the same onset slice is therefore necessary when dealing with
 * MIDI files where notes meant to be simultaneous are in fact time coded such
 * that they are not (due to manual encoding or due to encoding software
 * settings meant to incorporate "natural" rubato), as well as to deal properly
 * with very short notes (such as grace notes) that are not significant enough
 * to merit their own slice.
 * 
 * The details of how this grouping of near-simultaneous notes is performed is
 * specified in more detail in the constructor of this class. To begin with, a
 * threshold is specified indicating the fraction of a quarter note that is
 * small enough to be considered "simultaneous." There are then two different
 * algorithms provided as options for constructing note onset slices, each of
 * which use this threshold in different ways, and either one of which may be
 * used: 1) A new slice is started whenever a new note is encountered outside an
 * existing slice, and a look-ahead is then performed to also include in this
 * slice notes falling within the specified threshold after the first note, OR
 * 2) A new slice is once again initiated whenever a new note is encountered
 * outside an existing slice, but the new slice is centered at or after the
 * start of this note, at the location of the closest quantized (for the entire
 * piece) rhythmic interval indicated by the specified threshold; a look-ahead
 * and a look-behind are then both performed, each of a width specified by the
 * given threshold, and any note onsets falling within these intervals are
 * merged into the slice.
 * 
 * For those versions of the onset slices that include notes held from previous
 * slices, it is also possible to specify to the constructor an additional
 * threshold to filter out notes that are held just slightly past the point at
 * which a new slice is initiated. This is, once again, to account for encoding
 * issues associated with erroneous non-simultaneity, as discussed above.
 *
 * @author radamian and Cory McKay
 */
public class NoteOnsetAndNoteOffSliceContainer {
	/*
	 * PUBLIC FIELDS
	 ****************************************************************************************/

	/**
	 * The total number of note onset slices that the piece of music this object was
	 * given at instantiation was divided into. This value corresponds to the size
	 * of all the note onset slice data structures returned by the methods of this
	 * class.
	 */
	public final int NUMBER_OF_ONSET_SLICES;

	/*
	 * PRIVATE FIELDS
	 ***************************************************************************************/

	/**
	 * The note onset slices for the music passed to this object at instantiation,
	 * listed in the order that the slices occur temporally. The outer list index
	 * specifies the slice, and the inner list specifies the MIDI pitches in that
	 * slice, sorted from lowest pitch to highest pitch, and with duplicate pitches
	 * (in the same octave) removed. Pitches occurring very close to one another
	 * rhythmically are merged into the same slice, despite not being simultaneous.
	 * Only pitched notes are included (which is to say that Channel 10 unpitched
	 * instrument notes are excluded). Each slice of this type includes not only the
	 * notes starting in it, but also notes being sustained from previous slices.
	 * Notes from all MIDI tracks and channels are grouped together. This list has
	 * the same number of slices and the same slice synchronization as
	 * note_onset_slices_duplicate_pitches_included,
	 * note_onset_slices_only_new_onsets, note_onset_slices_by_track_and_channel,
	 * note_onset_slices_by_track_and_channel_only_new_onsets,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included,
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only, and
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included.
	 */
	private final LinkedList<LinkedList<Integer>> note_onset_slices;

	/**
	 * The note onset slices for the music passed to this object at instantiation,
	 * listed in the order that the slices occur temporally. The outer list index
	 * specifies the slice, and the inner list specifies the MIDI pitches in that
	 * slice, sorted from lowest pitch to highest pitch (if a pitch occurs multiple
	 * times, it IS included multiple times in the list). Pitches occurring very
	 * close to one another rhythmically are merged into the same slice, despite not
	 * being simultaneous. Only pitched notes are included (which is to say that
	 * Channel 10 unpitched instrument notes are excluded). Each slice of this type
	 * includes not only the notes starting in it, but also notes being sustained
	 * from previous slices. Notes from all MIDI tracks and channels are grouped
	 * together. This list has the same number of slices and the same slice
	 * synchronization as note_onset_slices, note_onset_slices_only_new_onsets,
	 * note_onset_slices_by_track_and_channel,note_onset_slices_by_track_and_channel_only_new_onsets,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included,
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only, and
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included.
	 */
	private final LinkedList<LinkedList<Integer>> note_onset_slices_duplicate_pitches_included;

	/**
	 * The note onset slices for the music passed to this object at instantiation,
	 * listed in the order that the slices occur temporally. The outer list index
	 * specifies the slice, and the inner list specifies the MIDI pitches in that
	 * slice, sorted from lowest pitch to highest pitch, and with duplicate pitches
	 * (in the same octave) removed. Pitches occurring very close to one another
	 * rhythmically are merged into the same slice, despite not being simultaneous.
	 * Only pitched notes are included (which is to say that Channel 10 unpitched
	 * instrument notes are excluded). Each slice of this type includes ONLY the
	 * notes starting in that slice, and does NOT include notes sustained from
	 * previous slices. Notes from all MIDI tracks and channels are grouped
	 * together. This list has the same number of slices and the same slice
	 * synchronization as note_onset_slices,
	 * note_onset_slices_duplicate_pitches_included,
	 * note_onset_slices_by_track_and_channel,
	 * note_onset_slices_by_track_and_channel_only_new_onsets,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included,
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only, and
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included.
	 */
	private final LinkedList<LinkedList<Integer>> note_onset_slices_only_new_onsets;

	/**
	 * The note onset slices for the music passed to this object at instantiation,
	 * separated out by track (first array index) and by channel (second array
	 * index). The outer list specifies the slice (the slices are listed in temporal
	 * order), and the inner list index specifies the MIDI pitches in that slice on
	 * that track and channel, sorted from lowest pitch to highest pitch, and with
	 * duplicate pitches (in the same octave) in the same track and channel removed.
	 * Pitches occurring very close to one another rhythmically are merged into the
	 * same slice, despite not being simultaneous. Only pitched notes are included
	 * (which is to say that Channel 10 unpitched instrument notes are excluded).
	 * Each slice of this type includes not only the notes starting in it, but also
	 * notes being sustained from previous slices in the same track and channel. If
	 * a note occurs in any track and channel, a matching (but potentially empty)
	 * slice will be created for every other track and channel. The list for every
	 * track and channel has the same number of slices and the same slice
	 * synchronization as note_onset_slices,
	 * note_onset_slices_duplicate_pitches_included,
	 * note_onset_slices_only_new_onsets,
	 * note_onset_slices_by_track_and_channel_only_new_onsets,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included,
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only, and
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included.
	 */
	private final LinkedList<LinkedList<Integer>>[][] note_onset_slices_by_track_and_channel;

	/**
	 * The note onset slices for the music passed to this object at instantiation,
	 * separated out by track (first array index) and by channel (second array
	 * index). The outer list index specifies the slice (the slices are listed in
	 * temporal order), and the inner list specifies the MIDI pitches in that slice
	 * on that track and channel, sorted from lowest pitch to highest pitch, and
	 * with duplicate pitches (in the same octave) in the same track and channel
	 * removed. Pitches occurring very close to one another rhythmically are merged
	 * into the same slice, despite not being simultaneous. Only pitched notes are
	 * included (which is to say that Channel 10 unpitched instrument notes are
	 * excluded). Each slice of this type includes ONLY the notes starting in it,
	 * and does NOT include notes being sustained from previous slices. If a note
	 * occurs in any track and channel, a matching (but potentially empty) slice
	 * will be created for every other track and channel. The list for every track
	 * and channel has the same number of slices and the same slice synchronization
	 * as note_onset_slices, note_onset_slices_duplicate_pitches_included,
	 * note_onset_slices_only_new_onsets, note_onset_slices_by_track_and_channel,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included,
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only, and
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included.
	 */
	private final LinkedList<LinkedList<Integer>>[][] note_onset_slices_by_track_and_channel_only_new_onsets;

	/**
	 * The note onset slices for the music passed to this object at instantiation,
	 * separated out by track (first array index) and by channel (second array
	 * index). The outer list index specifies the slice (the slices are listed in
	 * temporal order), and the inner list specifies the MIDI pitches in that slice
	 * on that track and channel (in this case, the list of pitches will always be
	 * empty or hold only one pitch). Each slice of this type includes ONLY the note
	 * presumed to belong to the melody; if multiple notes occur simultaneously in
	 * the same slice (on the same MIDI track and channel), then all notes but the
	 * highest note in the track and channel's slice are removed from the list.
	 * Slices of this type exclude notes belonging to the melody that are held from
	 * previous slices, and ONLY include notes whose onsets occur between the start
	 * and the end of that particular slice. Also, if the highest note is sustained
	 * from one note onset slice to the next, and is still the highest note in the
	 * second slice, then this is treated as if there is no change in melody, even
	 * if lower pitches in the same track and channel change (this will result in
	 * the second slice being left empty). Pitches occurring very close to one
	 * another rhythmically are merged into the same slice, despite not being
	 * simultaneous. Only pitched notes are included (which is to say that Channel
	 * 10 unpitched instrument notes are excluded). The list for every track and
	 * channel has the same number of slices and the same slice synchronization as
	 * note_onset_slices, note_onset_slices_duplicate_pitches_included,
	 * note_onset_slices_only_new_onsets, note_onset_slices_by_track_and_channel,
	 * note_onset_slices_by_track_and_channel_only_new_onsets,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included,
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only, and
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included.
	 */
	private final LinkedList<LinkedList<Integer>>[][] note_onset_slices_by_track_and_channel_only_melodic_lines;

	/**
	 * The note onset slices for the music passed to this object at instantiation,
	 * separated out by track (first array index) and by channel (second array
	 * index). The outer list index specifies the slice (the slices are listed in
	 * temporal order), and the inner list specifies the MIDI pitches in that slice
	 * on that track and channel (in this case, the list of pitches will always be
	 * empty or hold only one pitch). Each slice of this type includes ONLY the note
	 * presumed to belong to the melody; if multiple notes occur simultaneously in
	 * the same slice (on the same MIDI track and channel), then all notes but the
	 * highest note in the track and channel's slice are removed from the list.
	 * Unlike the note_onset_slices_by_track_and_channel_only_melodic_lines field,
	 * slices of this type DO include notes belonging to the melody that are held
	 * from previous slices. Pitches occurring very close to one another
	 * rhythmically are merged into the same slice, despite not being simultaneous.
	 * Only pitched notes are included (which is to say that Channel 10 unpitched
	 * instrument notes are excluded). The list for every track and channel has the
	 * same number of slices and the same slice synchronization as
	 * note_onset_slices, note_onset_slices_duplicate_pitches_included,
	 * note_onset_slices_only_new_onsets, note_onset_slices_by_track_and_channel,
	 * note_onset_slices_by_track_and_channel_only_new_onsets,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines,
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only, and
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included.
	 */
	private final LinkedList<LinkedList<Integer>>[][] note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included;

	/**
	 * The note onset slices for the music passed to this object at instantiation,
	 * separated out by track (first array index) and by channel (second array
	 * index). The outer list index specifies the slice (the slices are listed in
	 * temporal order), and the inner list specifies the MIDI pitches in that slice
	 * on that track and channel (in this case, the list of pitches will always be
	 * empty or hold only one pitch). Each slice of this type includes ONLY the
	 * lowest note sounding; if multiple notes occur simultaneously in the same
	 * slice (on the same MIDI track and channel), then all notes but the lowest
	 * note in the track and channel's slice are removed from the list. Slices of
	 * this type exclude notes that are held from previous slices, and ONLY include
	 * notes whose onsets occur between the start and the end of that particular
	 * slice. Pitches occurring very close to one another rhythmically are merged
	 * into the same slice, despite not being simultaneous. Only pitched notes are
	 * included (which is to say that Channel 10 unpitched instrument notes are
	 * excluded). The list for every track and channel has the same number of slices
	 * and the same slice synchronization as note_onset_slices,
	 * note_onset_slices_duplicate_pitches_included,
	 * note_onset_slices_only_new_onsets, note_onset_slices_by_track_and_channel,
	 * note_onset_slices_by_track_and_channel_only_new_onsets,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included,
	 * and
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included.
	 */
	private final LinkedList<LinkedList<Integer>>[][] note_onset_slices_by_track_and_channel_lowest_pitches_only;

	/**
	 * The note onset slices for the music passed to this object at instantiation,
	 * separated out by track (first array index) and by channel (second array
	 * index). The outer list index specifies the slice (the slices are listed in
	 * temporal order), and the inner list specifies the MIDI pitches in that slice
	 * on that track and channel (in this case, the list of pitches will always be
	 * empty or hold only one pitch). Each slice of this type includes ONLY the
	 * lowest note sounding; if multiple notes occur simultaneously in the same
	 * slice (on the same MIDI track and channel), then all notes but the lowest
	 * note in the track and channel's slice are removed from the list. Unlike
	 * note_onset_slices_by_track_and_channel_lowest_pitches_only, lowest notes held
	 * from previous slices ARE included in slices. Pitches occurring very close to
	 * one another rhythmically are merged into the same slice, despite not being
	 * simultaneous. Only pitched notes are included (which is to say that Channel
	 * 10 unpitched instrument notes are excluded). The list for every track and
	 * channel has the same number of slices and the same slice synchronization as
	 * note_onset_slices, note_onset_slices_duplicate_pitches_included,
	 * note_onset_slices_only_new_onsets, note_onset_slices_by_track_and_channel,
	 * note_onset_slices_by_track_and_channel_only_new_onsets,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines,
	 * note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included,
	 * and note_onset_slices_by_track_and_channel_lowest_pitches_only.
	 */
	private final LinkedList<LinkedList<Integer>>[][] note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included;

	/**
	 * Intended for sonority tracking. Adds "note-off slices" as well as onset
	 * slices. These note-off slices track when the vertical sonority changes due to
	 * one (or several) notes ending whilst other continue sounding.
	 */
	private final LinkedList<LinkedList<Integer>> note_onset_slices_note_off_slices_included;

	/**
	 * The note onset slices and note off slices for the music passed to this object
	 * at instantiation, separated out by track (first array index) and by channel
	 * (second array index). The outer list specifies the slice (the slices are
	 * listed in temporal order), and the inner list index specifies the MIDI
	 * pitches in that slice on that track and channel, sorted from lowest pitch to
	 * highest pitch, and with duplicate pitches (in the same octave) in the same
	 * track and channel removed. Pitches occurring very close to one another
	 * rhythmically are merged into the same slice, despite not being simultaneous.
	 * Only pitched notes are included (which is to say that Channel 10 unpitched
	 * instrument notes are excluded). Each slice of this type includes not only the
	 * notes starting in it, but also notes being sustained from previous slices in
	 * the same track and channel. If a note occurs in any track and channel, a
	 * matching (but potentially empty) slice will be created for every other track
	 * and channel. Likewise, if a note ends in any channel whilst a note is held in
	 * at least one other channel, a slice is created for every track and channel.
	 * The list for every track and channel has the same number of slices and the
	 * same slice synchronization as note_onset_slices_note_off_slices_included,
	 * rhythmic_value_slices_by_track_and_channel_note_offs_included and
	 * smallest_rhythmic_value_by_onset_and_note_off_slice
	 */
	private final LinkedList<LinkedList<Integer>>[][] note_onset_slices_by_track_and_channel_note_offs_included;

	/**
	 * The notes belonging to the melodic lines (defined here as the highest pitch
	 * in each note onset slice from which this data structure is built) in the
	 * music, separated out by track (first array index) and by channel (second
	 * array index). Each array entry is a list of NoteInfo objects in the order
	 * they occur, representing the melodic line on that track and channel.
	 */
	private final LinkedList<NoteInfo>[][] melodic_notes_by_track_and_channel;

	/**
	 * A structure containing the rhythmic values of the notes contained in
	 * note_onset_slices_by_track_and_channel_only_melodic_lines. Each rhythmic
	 * value specifies a tempo-independent note duration: each (quantized) duration
	 * is expressed as a fraction of a quarter note (e.g. a value of 0.5 corresponds
	 * to the duration of an eighth note). The supported (rhythmically quantized)
	 * values are 0.125, 0.25, 0.33333333, 0.5, 0.66666667, 0.75, 1.0, 2.0, 3.0,
	 * 4.0, 6.0, 8.0, 10.0 and 12.0. Like the
	 * note_onset_slices_by_track_and_channel_only_melodic_lines field, the rhythmic
	 * values are separated out by track (first array index) and by channel (second
	 * array index). The outer list index specifies the slice (the slices are listed
	 * in temporal order), and the inner list specifies the rhythmic value of the
	 * note presumed to belong to the melody in that slice on that track and channel
	 * (the list of will always be empty or hold only one rhythmic value). This
	 * structure excludes rhythmic values of notes belonging to the melody that are
	 * held from previous slices. The list for every track and channel has the same
	 * number of slices and the same slice synchronization as all varieties of note
	 * onset slice.
	 */
	private final LinkedList<LinkedList<Double>>[][] rhythmic_value_slices_by_track_and_channel_only_melodic_lines;

	/**
	 * A structure containing the rhythmic values of the notes contained in
	 * note_onset_slices_note_off_slices_included. Each rhythmic value specifies a
	 * tempo-independent note duration: each (quantized) duration is expressed as a
	 * fraction of a quarter note (e.g. a value of 0.5 corresponds to the duration
	 * of an eighth note). The supported (rhythmically quantized) values are 0.125,
	 * 0.25, 0.33333333, 0.5, 0.66666667, 0.75, 1.0, 2.0, 3.0, 4.0, 6.0, 8.0, 10.0
	 * and 12.0. Like the note_onset_slices_by_track_and_channel_only_melodic_lines
	 * field, the rhythmic values are separated out by track (first array index) and
	 * by channel (second array index). The outer list index specifies the slice
	 * (the slices are listed in temporal order), and the inner list specifies the
	 * rhythmic value of the note presumed to belong to the melody in that slice on
	 * that track and channel (the list of will always be empty or hold only one
	 * rhythmic value). This structure excludes rhythmic values of notes belonging
	 * to the melody that are held from previous slices. The list for every track
	 * and channel has the same number of slices and the same slice synchronization
	 * as all varieties of note onset slice.
	 */
	private final LinkedList<LinkedList<Double>>[][] rhythmic_value_slices_by_track_and_channel_note_offs_included;

	/**
	 * A structure containing the smallest rhythmic value of each onset slice in
	 * note_onset_slices_by_track_and_channel_only_melodic_lines. Each rhythmic
	 * value specifies a tempo-independent note duration: each (quantized) duration
	 * is expressed as a fraction of a quarter note (e.g. a value of 0.5 corresponds
	 * to the duration of an eighth note). The supported (rhythmically quantized)
	 * values are 0.125, 0.25, 0.33333333, 0.5, 0.66666667, 0.75, 1.0, 2.0, 3.0,
	 * 4.0, 6.0, 8.0, 10.0 and 12.0. The outer list index specifies the slice (the
	 * slices are listed in temporal order), and the inner list specifies the
	 * rhythmic value of the note presumed to belong to the melody in that slice on
	 * that track and channel (the list of will always be empty or hold only one
	 * rhythmic value). This structure excludes rhythmic values of notes belonging
	 * to the melody that are held from previous slices. The list for every track
	 * and channel has the same number of slices and the same slice synchronization
	 * as all varieties of note onset slice.
	 */
	private final LinkedList<Double> smallest_rhythmic_value_by_onset_and_note_off_slice;

	/**
	 * A map that takes the midi tick and returns the notes that have their onsets
	 * on that tick
	 */
	private final Map<Integer, List<NoteInfo>> note_tick_map;

	/**
	 * The number of tracks in the midi sequence
	 */

	private final int number_of_midi_tracks;

	/**
	 * Resolution of the midi file, i.e. the number of ticks per quarter note.
	 */
	private final int midi_resolution;

	/**
	 * The number of channels supported by the MIDI protocol.
	 */
	private static final int NUMBER_OF_MIDI_CHANNELS = 16;

	/**
	 * Lower bounds of for the number of ticks a given rhythmic value can have based
	 * on the midi resolution
	 */
	private final int[] lower_bound_ticks_per_note_value;

	/*
	 * CONSTRUCTOR
	 ******************************************************************************************/

	/**
	 * Parse the specified MIDI sequence into onset slices stored in this object.
	 *
	 * @param midi_sequence               The MIDI sequence to extract information
	 *                                    from.
	 * 
	 * @param tracks_from_sequence        An array of tracks contained in
	 *                                    midi_sequence, and already parsed from it.
	 * 
	 * @param all_notes_from_sequence     Information on the pitch, start tick, end
	 *                                    tick, track and channel of every note in
	 *                                    midi_sequence (including Channel 10
	 *                                    unpitched notes).
	 * 
	 * @param note_simultaneity_threshold The largest rhythmic distance, measured as
	 *                                    a fraction of a quarter note, that can
	 *                                    separate two note onsets for them to be
	 *                                    treated as effectively simultaneous by
	 *                                    merging them into the same note onset
	 *                                    slice.
	 * 
	 * @param use_free_lookahead_only     Governs which algorithm is used to break
	 *                                    the music into note onset slices. If this
	 *                                    is true, then a new slice is started
	 *                                    whenever a new note is encountered outside
	 *                                    an existing slice, and then notes falling
	 *                                    within the note_simultaneity_threshold
	 *                                    after it are merged into this slice. If
	 *                                    this is false, then a new slice is still
	 *                                    initiated whenever a new note is
	 *                                    encountered outside an existing slice, but
	 *                                    the new slice is centered at or after the
	 *                                    start of this note, at the location of the
	 *                                    closest quantized (for the entire piece)
	 *                                    rhythmic interval specified by
	 *                                    note_simultaneity_threshold; a look-ahead
	 *                                    and a look-behind are then both performed,
	 *                                    each of width note_simultaneity_threshold,
	 *                                    and any note onsets falling within these
	 *                                    intervals are merged into the slice.
	 * 
	 * @param remove_notes_held_too_long  Whether to exclude from new slices notes
	 *                                    held from previous slices whose offsets
	 *                                    are slightly past the edge of the new
	 *                                    onset slice being created.
	 * 
	 * @param held_note_edge_threshold    The minimum rhythmic distance, measured as
	 *                                    a fraction of a quarter note, that a held
	 *                                    note must sound from a given tick to be
	 *                                    included in an onset slice being created
	 *                                    at that tick, when
	 *                                    remove_notes_held_too_long is true.
	 *                                    Ignored if it is false.
	 */
	public NoteOnsetAndNoteOffSliceContainer(Sequence midi_sequence,
			Track[] tracks_from_sequence,
			CollectedNoteInfo all_notes_from_sequence,
			double note_simultaneity_threshold,
			boolean use_free_lookahead_only,
			boolean remove_notes_held_too_long,
			double held_note_edge_threshold) {
		// Initialize final variables related to the midi sequence and not note onset
		// slices
		number_of_midi_tracks = tracks_from_sequence.length;
		midi_resolution = midi_sequence.getResolution();
		note_tick_map = all_notes_from_sequence.getStartTickNoteMap();

		// The number of ticks defining the rhythmic region before and/or after the
		// start of a new slice, in which notes will be merged into that slice (to
		// account for small rhythmic offsets). Notes separated by a larger number of
		// ticks will be placed into separate slices.
		int lookahead_or_lookbehind_ticks = (int) (midi_resolution * note_simultaneity_threshold);

		// A held note whose rhythmic offset is within this value in ticks from the the
		// tick at which a new onset slice is being created will not be included in the
		// onset slice being built, since it is assumed the note is being erroneously
		// held too long.
		int held_note_offset_error_ticks = (int) (midi_resolution * held_note_edge_threshold);

		// Initialize tick lower bounds for rhythmic values based on ticks per quarter
		// note for the midi sequence
		lower_bound_ticks_per_note_value = constructRhythmicLowerBounds();

		// Initialize all onset_slice and note_off_slice lists
		note_onset_slices = new LinkedList<>();
		note_onset_slices_duplicate_pitches_included = new LinkedList<>();
		note_onset_slices_only_new_onsets = new LinkedList<>();
		note_onset_slices_note_off_slices_included = new LinkedList<>();
		note_onset_slices_by_track_and_channel = initializeTnCLinkedList();
		note_onset_slices_by_track_and_channel_only_new_onsets = initializeTnCLinkedList();
		note_onset_slices_by_track_and_channel_only_melodic_lines = initializeTnCLinkedList();
		note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included = initializeTnCLinkedList();
		note_onset_slices_by_track_and_channel_lowest_pitches_only = initializeTnCLinkedList();
		note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included = initializeTnCLinkedList();
		note_onset_slices_by_track_and_channel_note_offs_included = initializeTnCLinkedList();
		rhythmic_value_slices_by_track_and_channel_only_melodic_lines = initializeTnCLinkedList();
		rhythmic_value_slices_by_track_and_channel_note_offs_included = initializeTnCLinkedList();
		melodic_notes_by_track_and_channel = initializeTnCLinkedList();
		smallest_rhythmic_value_by_onset_and_note_off_slice = new LinkedList<>();

		// A working list of notes sounding on a given MIDI tick, including both notes
		// starting on this tick and notes still sounding from earlier ticks. Numbers
		// indicate MIDI pitch.
		LinkedList<NoteInfo> notes_sounding = new LinkedList<>();

		// Working tables of the last note encountered in each track and channel that is
		// considered to comprise that track and channel's melody (i.e. the highest note
		// sounding in each slice for that track and channel), and of the lowest note
		// sounding in each slice for each track and channel.
		NoteInfo[][] melodic_notes = initializeNoteInfoArray();
		NoteInfo[][] lowest_notes = initializeNoteInfoArray();
		NoteInfo[][] all_notes = initializeNoteInfoArray();

		// Index of note onset slice currently being built
		int onset_slice_id = 0;
		int all_slice_id = 0;

		// Iterate through the piece tick-by-tick
		for (int tick = 0; tick < midi_sequence.getTickLength(); tick++) {
			List<NoteInfo> notes_starting_on_tick = note_tick_map.get(tick);

			// Check if current tick is an onset slice by whether it has pitched notes
			// starting on it
			boolean is_note_onset_slice = isOnsetSlice(notes_starting_on_tick);
			boolean is_note_off_slice = false;

			// Note off logic is very inefficient: refactor later to be similar to note tick
			// map
			if (!is_note_onset_slice)
				is_note_off_slice = isNoteOffSlice(tick, all_notes_from_sequence);

			// Add onset slice or note off slice to expected variables
			if (is_note_onset_slice || is_note_off_slice) {
				// Create new onset slices
				LinkedList<Integer> onset_slice = new LinkedList<>();
				LinkedList<Integer> onset_slice_duplicate_pitches_included = new LinkedList<>();
				LinkedList<Integer> onset_slice_only_new_onsets = new LinkedList<>();

				// Adds new empty linked lists to all track and channel onset slice lists. If
				// the current slice is an onset slice, it does so to all of them, if it is a
				// note off slice, it only adds lists to the specific note off included lists
				if (is_note_onset_slice)
					extendOnsetSliceTnCs();
				else
					extendNoteOffSliceTnCs();

				// Gather all notes that need to be added to onset slice lists. Separates out
				// those that only track new onsets
				List<NoteInfo> to_add = new ArrayList<>();
				List<NoteInfo> to_add_only_new_onsets = new ArrayList<>();

				// Remove notes no longer sounding from notes_sounding, and add notes still
				// sounding to onset_slice and note_onset_slices_by_track_and_channel. Update
				// melodic_notes.
				if (!(notes_sounding.isEmpty())) {
					// Notes to remove from notes_sounding
					List<NoteInfo> to_remove = getSoundingNotesToRemove(
							notes_sounding,
							tick,
							held_note_offset_error_ticks,
							remove_notes_held_too_long);

					// Remove from notes_sounding notes marked as no longer sounding
					notes_sounding.removeAll(to_remove);
					removeFromNoteInfoArrays(to_remove, new NoteInfo[][][] {
							melodic_notes, lowest_notes, all_notes });

					// Go through all the remaining notes and add them to "to_add"
					for (NoteInfo note_sounding : notes_sounding) {
						to_add.add(note_sounding);
					}
				}

				// Add notes starting on the current tick to the onset slice fields (except
				// note_onset_slices_by_track_and_channel_only_melodic_lines)
				if (is_note_onset_slice) { // if is_note_off_slice: no notes starting on this tick by definition
					for (NoteInfo note : notes_starting_on_tick)
						if (note.getChannel() != 10 - 1) { // Exclude Channel 10 (percussion)
							to_add.add(note);
							to_add_only_new_onsets.add(note);
						}
				}

				// Note the tick at which the new onset window was initiated
				int original_tick = tick;

				// Perform a look-ahead just past the onset of this new slice, and add pitches
				// to the slice if they fall within the lookahead_ticks margin. (Do not add
				// notes to note_onset_slices_by_track_and_channel_only_melodic_lines yet,
				// however).
				if (use_free_lookahead_only) {
					for (int i = tick + 1; i < original_tick + lookahead_or_lookbehind_ticks; i++) {
						// All notes starting on tick i
						List<NoteInfo> notes_starting_on_this_tick = note_tick_map.get(i);

						// If there is at least one note starting on tick i
						if (notes_starting_on_this_tick != null) {// TO DO: add logic to merge note off slices If
																	// lookahead finds note on for a note off slice: the
																	// slice is now no longer a note off slice, but an
																	// onset slice
							if (is_note_off_slice) {
								is_note_off_slice = false;
								is_note_onset_slice = true;
							}
							// Add all notes starting on this tick to the slice
							for (NoteInfo note : notes_starting_on_this_tick)
								if (note.getChannel() != 10 - 1) {// Exclude Channel 10 (percussion)
									to_add.add(note);
									to_add_only_new_onsets.add(note);
								}

							// Jump to the start tick of the nearby note to avoid duplication upon next
							// outer loop iteration
							tick = i;
						}
					}
				}

				// Perform lookahead and lookbehind from the next tick quantized to the division
				// specified by the note_simultaneity_threshold, and add pitches to slices as
				// encountered (except to
				// note_onset_slices_by_track_and_channel_only_melodic_lines).
				else {
					// The closest tick following the initialization tick of this note onset slice,
					// which can only occur on a quantized, idealized sub-beat (as defined by the
					// note_simultaneity_threshold). In other words, the tick corresponding to the
					// center of the note onset slice is snapped forward to the tick of the closest
					// following rhythmic division.
					int idealized_subbeat_tick = (int) Math.floor(tick + (lookahead_or_lookbehind_ticks
							- (tick % lookahead_or_lookbehind_ticks)));

					// Go through all ticks in the slice, doing both a look-ahead and look-behind
					// from the rhythmically quantized centerpoint of this slice
					for (int i = idealized_subbeat_tick - lookahead_or_lookbehind_ticks; i < idealized_subbeat_tick
							+ lookahead_or_lookbehind_ticks; i++) {
						// All notes starting on tick i
						List<NoteInfo> notes_starting_on_this_tick = note_tick_map.get(i);

						// If there is at least one note starting on tick i
						if (notes_starting_on_this_tick != null) { // TO DO: add logic for merging note off slices If
																	// note on found for a note off slice: the slice is
																	// now no longer a note off slice, but an onset
																	// slice
							if (is_note_off_slice) {
								is_note_off_slice = false;
								is_note_onset_slice = true;
							}
							// Add all notes starting on this tick to the slice
							for (NoteInfo note : notes_starting_on_this_tick)
								if (note.getChannel() != 10 - 1) { // Exclude Channel 10 (percussion)
									if (i != original_tick) {
										to_add.add(note);
										to_add_only_new_onsets.add(note);
									}
								}

							// Jump to the start tick of the nearby note to avoid duplication upon next
							// outer loop iteration.
							if (i > original_tick)
								tick = i;
						}
					}
				}

				// PROBABLY NEEDS TO BE MOVED INSIDE "if(is onset slice)"
				for (NoteInfo note : to_add) {
					int pitch = note.getPitch();
					int track = note.getTrack();
					int channel = note.getChannel();

					// Always add
					onset_slice_duplicate_pitches_included.add(pitch);

					// Add only if not duplicate
					addNonDuplicate(onset_slice, pitch);
					addNonDuplicate(notes_sounding, note);
					addNonDuplicate(
							note_onset_slices_by_track_and_channel[track][channel].get(onset_slice_id),
							pitch);
					addNonDuplicate(
							note_onset_slices_by_track_and_channel_note_offs_included[track][channel]
									.get(onset_slice_id),
							pitch);

					// Replace notes in note info arrays if they were removed or if the replacement
					// criteria is met. For lowest notes this is if the note is lower than the one
					// currently in the array, for melodic notes if it is higher. No such criteria
					// exists for "all notes". These criteria are passed to the helper routine with
					// "1" for the lowest note criterion, "2" for melodic notes and "0" for all
					// notes.
					replaceInNoteInfoArrays(
							track,
							channel,
							pitch,
							note,
							new NoteInfo[][][] { melodic_notes, lowest_notes, all_notes },
							new Integer[] { 2, 1, 0 });
				}
				for (NoteInfo note : to_add_only_new_onsets) {
					int pitch = note.getPitch();
					int track = note.getTrack();
					int channel = note.getChannel();

					// Add only if not duplicate
					addNonDuplicate(onset_slice_only_new_onsets, pitch);
					addNonDuplicate(
							note_onset_slices_by_track_and_channel_only_new_onsets[track][channel].get(onset_slice_id),
							pitch);
				}

				// Add melody pitches to
				// note_onset_slices_by_track_and_channel_only_melodic_lines and
				// note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included,
				// and the corresponding NoteInfo objects to melodic_notes_by_track_and_channel.
				// Add the lowest pitches to
				// note_onset_slices_by_track_and_channel_lowest_pitches_only and
				// note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included
				if (is_note_onset_slice) {
					for (int n_track = 0; n_track < number_of_midi_tracks; n_track++)
						for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++) {
							NoteInfo melody_note = melodic_notes[n_track][chan];
							if (melody_note != null) {
								note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included[n_track][chan]
										.get(onset_slice_id).add(melody_note.getPitch());

								// Check if the onset of the note belonging to the melody is between the start
								// and end of this particular slice (i.e. exclude notes held from previous
								// slices)
								if (melody_note.getStartTick() >= original_tick && melody_note.getStartTick() <= tick) {
									note_onset_slices_by_track_and_channel_only_melodic_lines[n_track][chan]
											.get(onset_slice_id).add(melody_note.getPitch());
									melodic_notes_by_track_and_channel[n_track][chan].add(melody_note);

									// The duration in ticks of this melodic note + 1 needed: note that last for all
									// of tick 1 and tick 2 is not 2 - 1 = 1 tick long, but 2 ticks long
									int duration_in_ticks = melody_note.getEndTick() - melody_note.getStartTick() + 1;

									// Add the fraction of a quarter note corresponding to the quantized rhythmic
									// value of the melodic note to
									// rhythmic_value_slices_by_track_and_channel_only_melodic_lines
									double quant_rval = quantizeRhythmicValues(duration_in_ticks);
									if (quant_rval != 0.0)
										rhythmic_value_slices_by_track_and_channel_only_melodic_lines[n_track][chan]
												.get(onset_slice_id).add(quant_rval);
								}
							}

							NoteInfo lowest_note = lowest_notes[n_track][chan];
							if (lowest_note != null) {
								note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included[n_track][chan]
										.get(onset_slice_id).add(lowest_note.getPitch());

								if (lowest_note.getStartTick() >= original_tick && lowest_note.getStartTick() <= tick)
									note_onset_slices_by_track_and_channel_lowest_pitches_only[n_track][chan]
											.get(onset_slice_id).add(lowest_note.getPitch());
							}

							NoteInfo all_note = all_notes[n_track][chan];
							if (all_note != null) {
								// Check if the onset of the note is between the start and end of this
								// particular slice (i.e. exclude notes held from previous slices)
								if (all_note.getStartTick() >= original_tick &&
										all_note.getStartTick() <= tick) {
									// The duration in ticks of this note
									int duration_in_ticks = all_note.getEndTick() - all_note.getStartTick() + 1;

									// Add the fraction of a quarter note corresponding to the quantized rhythmic
									// value of the melodic note to
									// rhythmic_value_slices_by_track_and_channel_only_melodic_lines
									double quant_rval = quantizeRhythmicValues(duration_in_ticks);
									if (quant_rval != 0.0)
										rhythmic_value_slices_by_track_and_channel_note_offs_included[n_track][chan]
												.get(onset_slice_id).add(quant_rval);
								}
							}

						}
				} else {
					for (int n_track = 0; n_track < number_of_midi_tracks; n_track++)
						for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++) {
							for (int curr_note_id = 0; curr_note_id < note_onset_slices_by_track_and_channel_note_offs_included[n_track][chan]
									.get(all_slice_id).size(); curr_note_id++) {
								break;
								// NoteInfo current_note = ; // impossible with current logic

							}

						}
				}
				// Get smallest rhythmic value on each onset
				for (int n_onset = 0; n_onset < note_onset_slices.size(); n_onset++) {
					double smallest_rhythmic_value = 12.0;
					for (int n_track = 0; n_track < rhythmic_value_slices_by_track_and_channel_note_offs_included.length; n_track++) {
						for (int n_chan = 0; n_chan < rhythmic_value_slices_by_track_and_channel_note_offs_included[n_track].length; n_chan++) {
							LinkedList<Double> current_onset = rhythmic_value_slices_by_track_and_channel_note_offs_included[n_track][n_chan]
									.get(n_onset);
							if (current_onset.size() > 0) {
								if (current_onset.get(0) < smallest_rhythmic_value) {
									smallest_rhythmic_value = rhythmic_value_slices_by_track_and_channel_note_offs_included[n_track][n_chan]
											.get(n_onset).get(0);
								}
							}
						}
					}
					smallest_rhythmic_value_by_onset_and_note_off_slice.add(smallest_rhythmic_value);
				}

				// Sort pitches in each slices to be in order of increasing pitch
				onset_slice.sort((s1, s2) -> s1.compareTo(s2));
				onset_slice_duplicate_pitches_included.sort((s1, s2) -> s1.compareTo(s2));
				onset_slice_only_new_onsets.sort((s1, s2) -> s1.compareTo(s2));
				for (int n_track = 0; n_track < number_of_midi_tracks; n_track++)
					for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++) {
						note_onset_slices_by_track_and_channel[n_track][chan].get(onset_slice_id)
								.sort((s1, s2) -> s1.compareTo(s2));
						note_onset_slices_by_track_and_channel_only_new_onsets[n_track][chan].get(onset_slice_id)
								.sort((s1, s2) -> s1.compareTo(s2));
					}

				// Add onset slices not by track and channel to their respective fields
				if (is_note_onset_slice) {
					note_onset_slices.add(onset_slice);
					note_onset_slices_duplicate_pitches_included.add(onset_slice_duplicate_pitches_included);
					note_onset_slices_only_new_onsets.add(onset_slice_only_new_onsets);
					note_onset_slices_note_off_slices_included.add(onset_slice);
					onset_slice_id++;
					all_slice_id++;
				} else {
					note_onset_slices_note_off_slices_included.add(onset_slice);
					all_slice_id++;
				}
			}
		}

		// Set the NUMBER_OF_ONSET_SLICES field equal to the number of slices created
		// for the music as a whole
		NUMBER_OF_ONSET_SLICES = note_onset_slices.size();
	}

	/*
	 * PRIVATE METHODS
	 **************************************************************************************/

	private int[] constructRhythmicLowerBounds() {
		// The number of ticks corresponding to each note value in the form of an array
		int target_ticks_per_note_value[] = new int[] { midi_resolution / 8, // i=0
				midi_resolution / 4, // i=1
				midi_resolution / 3, // i=2
				midi_resolution / 2, // i=3
				midi_resolution * 2 / 3, // i=4
				midi_resolution * 3 / 4, // i=5
				midi_resolution, // i=6
				midi_resolution * 3 / 2, // i=7
				midi_resolution * 2, // i=8
				midi_resolution * 3, // i=9
				midi_resolution * 4, // i=10
				midi_resolution * 6, // i=11
				midi_resolution * 8, // i=12
				midi_resolution * 12 }; // i=13

		// The lowest number of ticks that a note of the given value can have
		int lower_bounds[] = new int[target_ticks_per_note_value.length];
		lower_bounds[0] = 0;
		for (int i = 1; i < lower_bounds.length; i++) {
			lower_bounds[i] = target_ticks_per_note_value[i - 1] +
					(target_ticks_per_note_value[i] - target_ticks_per_note_value[i - 1]) / 2;
		}
		return lower_bounds;
	}

	private double quantizeRhythmicValues(int duration_in_ticks) {

		// The index of lower_bound_ticks_per_note_value to which the note's duration in
		// ticks corresponds
		int lower_bound_ticks_per_note_value_index = 0;

		// Map the melodic note's duration in ticks to its appropriate rhythmic value
		for (int i = 0; i < lower_bound_ticks_per_note_value.length; i++) {
			if (i == lower_bound_ticks_per_note_value.length - 1)
				lower_bound_ticks_per_note_value_index = i;
			else if (duration_in_ticks < lower_bound_ticks_per_note_value[i + 1]) {
				lower_bound_ticks_per_note_value_index = i;
				break;
			}
		}

		// Return the fraction of a quarter note corresponding to the quantized rhythmic
		// value
		switch (lower_bound_ticks_per_note_value_index) {
			case 0:
				return 1.0 / 8.0;
			case 1:
				return 1.0 / 4.0;
			case 2:
				return 1.0 / 3.0;
			case 3:
				return 1.0 / 2.0;
			case 4:
				return 2.0 / 3.0;
			case 5:
				return 3.0 / 4.0;
			case 6:
				return 1.0;
			case 7:
				return 1.5;
			case 8:
				return 1.0 * 2.0;
			case 9:
				return 1.0 * 3.0;
			case 10:
				return 1.0 * 4.0;
			case 11:
				return 1.0 * 6.0;
			case 12:
				return 1.0 * 8.0;
			case 13:
				return 1.0 * 12.0;
		}
		return 0.0;
	}

	/**
	 * Returns true if the current slice is a note onset slice
	 * 
	 * @param notes_starting_on_tick
	 * @return
	 */
	private boolean isOnsetSlice(List<NoteInfo> notes_starting_on_tick) {
		if (notes_starting_on_tick != null) {
			// Check that there is at least one pitched note for which an onset slice should
			// be created.
			boolean pitched_note_on_tick = false;
			for (NoteInfo note : notes_starting_on_tick)
				if (note.getChannel() != 10 - 1)
					pitched_note_on_tick = true;

			// Populate the slice if there is a pitched note starting on this tick
			if (pitched_note_on_tick)
				return true;
		}
		return false;
	}

	private boolean isNoteOffSlice(
			int tick,
			CollectedNoteInfo all_notes) {
		List<NoteInfo> current_sounding_notes = new ArrayList<>();
		List<NoteInfo> previous_sounding_notes = new ArrayList<>();
		for (int n_track = 0; n_track < number_of_midi_tracks; n_track++) {
			for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++) {
				current_sounding_notes.addAll(all_notes.getNotesSoundingAtTickOnTrackAndChannel(
						tick, n_track, chan));
				previous_sounding_notes.addAll(all_notes.getNotesSoundingAtTickOnTrackAndChannel(
						tick - 1, n_track, chan));
			}
		}
		boolean note_off_occured = false;
		for (int n_track = 0; n_track < number_of_midi_tracks; n_track++) {
			for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++) {
				if (!previous_sounding_notes.equals(current_sounding_notes)) {
					note_off_occured = true;
					break;
				}
			}
			if (note_off_occured)
				break;
		}
		if (note_off_occured) {
			LinkedList<Integer> note_off_slice = new LinkedList<>();
			for (int n_track = 0; n_track < number_of_midi_tracks; n_track++) {
				for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++) {
					if (current_sounding_notes.size() != 0) {
						for (NoteInfo current_note : current_sounding_notes) {
							note_off_slice.add(current_note.getPitch());
						}
					}
				}
			}
			if (note_off_slice.size() != 0)
				return true;
		}
		return false;
	}

	private <T> LinkedList<T>[][] initializeTnCLinkedList() {
		LinkedList<T>[][] tnc_list = new LinkedList[number_of_midi_tracks][NUMBER_OF_MIDI_CHANNELS];
		for (int n_track = 0; n_track < number_of_midi_tracks; n_track++)
			for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++)
				tnc_list[n_track][chan] = new LinkedList<>();
		return tnc_list;
	}

	private NoteInfo[][] initializeNoteInfoArray() {
		NoteInfo[][] ninf_array = new NoteInfo[number_of_midi_tracks][NUMBER_OF_MIDI_CHANNELS];
		for (int n_track = 0; n_track < number_of_midi_tracks; n_track++)
			for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++)
				ninf_array[n_track][chan] = null;
		return ninf_array;
	}

	private void extendOnsetSliceTnCs() {
		for (int n_track = 0; n_track < number_of_midi_tracks; n_track++)
			for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++) {
				note_onset_slices_by_track_and_channel[n_track][chan].add(new LinkedList<>());
				note_onset_slices_by_track_and_channel_only_new_onsets[n_track][chan].add(new LinkedList<>());
				note_onset_slices_by_track_and_channel_only_melodic_lines[n_track][chan].add(new LinkedList<>());
				note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included[n_track][chan]
						.add(new LinkedList<>());
				note_onset_slices_by_track_and_channel_lowest_pitches_only[n_track][chan].add(new LinkedList<>());
				note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included[n_track][chan]
						.add(new LinkedList<>());
				note_onset_slices_by_track_and_channel_note_offs_included[n_track][chan].add(new LinkedList<>());
				rhythmic_value_slices_by_track_and_channel_only_melodic_lines[n_track][chan].add(new LinkedList<>());
				rhythmic_value_slices_by_track_and_channel_note_offs_included[n_track][chan].add(new LinkedList<>());
			}
	}

	private void extendNoteOffSliceTnCs() {
		for (int n_track = 0; n_track < number_of_midi_tracks; n_track++)
			for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++) {
				note_onset_slices_by_track_and_channel_note_offs_included[n_track][chan].add(new LinkedList<>());
				rhythmic_value_slices_by_track_and_channel_note_offs_included[n_track][chan].add(new LinkedList<>());
			}
	}

	private List<NoteInfo> getSoundingNotesToRemove(
			LinkedList<NoteInfo> sounding_notes,
			int tick,
			int held_note_offset_error_ticks,
			boolean remove_notes_held_too_long) {
		List<NoteInfo> to_remove = new ArrayList<>();

		// Go through all the notes currently in notes_sounding, remove or add them as
		// appropriate
		for (NoteInfo note_sounding : sounding_notes) {
			// Remove a note from notes_sounding if it ended before this tick
			if (note_sounding.getEndTick() <= tick)
				to_remove.add(note_sounding);

			// If the remove_notes_held_too_long option is selected, then also remove notes
			// whose end tick is past the start of this slice by less than a margin of
			// held_note_offset_error_ticks.
			else if (remove_notes_held_too_long)
				if (note_sounding.getEndTick() < tick + held_note_offset_error_ticks)
					to_remove.add(note_sounding);
		}
		return to_remove;
	}

	private void removeFromNoteInfoArrays(
			List<NoteInfo> to_remove,
			NoteInfo[][][] note_info_arrays) {
		for (NoteInfo note : to_remove)
			for (NoteInfo[][] note_info_array : note_info_arrays)
				if (note_info_array[note.getTrack()][note.getChannel()] == note)
					note_info_array[note.getTrack()][note.getChannel()] = null;
	}

	private <T> LinkedList<T> addNonDuplicate(
			LinkedList<T> slice_list,
			T element_to_add) {
		if (!slice_list.contains(element_to_add))
			slice_list.add(element_to_add);
		return slice_list;
	}

	private void replaceInNoteInfoArrays(
			int track,
			int channel,
			int pitch,
			NoteInfo note,
			NoteInfo[][][] note_info_arrays,
			Integer[] replacement_criteria) throws IllegalArgumentException {
		if (note_info_arrays.length != replacement_criteria.length)
			throw new IllegalArgumentException(
					note_info_arrays.length + " replacement criteria expected, but " +
							replacement_criteria.length + "were supplied.");
		for (int i = 0; i < note_info_arrays.length; i++) {
			switch (replacement_criteria[i]) {
				case 0:
					if (note_info_arrays[i] == null)
						note_info_arrays[i][track][channel] = note;
					break;
				case 1:
					if (note_info_arrays[i] == null ||
							pitch < note_info_arrays[i][track][channel].getPitch()) {
						note_info_arrays[i][track][channel] = note;
					}
					break;
				case 2:
					if (note_info_arrays[i] == null ||
							pitch > note_info_arrays[i][track][channel].getPitch()) {
						note_info_arrays[i][track][channel] = note;
					}
					break;
				default:
					throw new IllegalArgumentException("Unexpected replacement criterion encountered: "
							+ replacement_criteria[i] + ".");
			}
		}

	}

	/*
	 * PUBLIC METHODS
	 **************************************************************************************/

	/**
	 * Returns the note onset slices for the music passed to this object at
	 * instantiation, listed in the order that the slices occur temporally. The
	 * outer list index specifies the slice, and the inner list specifies the MIDI
	 * pitches in that slice, sorted from lowest pitch to highest pitch, and with
	 * duplicate pitches (in the same octave) removed. Pitches occurring very close
	 * to one another rhythmically are merged into the same slice, despite not being
	 * simultaneous. Only pitched notes are included (which is to say that Channel
	 * 10 unpitched instrument notes are excluded). Each slice of this type includes
	 * not only the notes starting in it, but also notes being sustained from
	 * previous slices. Notes from all MIDI tracks and channels are grouped
	 * together. This list has the same number of slices and the same slice
	 * synchronization as the other slice data structures returned by the methods of
	 * this class.
	 * 
	 * @return The list of note onset slices of this type derived from the MIDI
	 *         parsed by this object at instantiation.
	 */
	public LinkedList<LinkedList<Integer>> getNoteOnsetSlices() {
		return note_onset_slices;
	}

	/**
	 * Returns the note onset slices for the music passed to this object at
	 * instantiation, listed in the order that the slices occur temporally. The
	 * outer list index specifies the slice, and the inner list specifies the MIDI
	 * pitches in that slice, sorted from lowest pitch to highest pitch (if a pitch
	 * occurs multiple times, it IS included multiple times in the list). Pitches
	 * occurring very close to one another rhythmically are merged into the same
	 * slice, despite not being simultaneous. Only pitched notes are included (which
	 * is to say that Channel 10 unpitched instrument notes are excluded). Each
	 * slice of this type includes not only the notes starting in it, but also notes
	 * being sustained from previous slices. Notes from all MIDI tracks and channels
	 * are grouped together. This list has the same number of slices and the same
	 * slice synchronization as the other slice data structures returned by the
	 * methods of this class.
	 * 
	 * @return The list of note onset slices of this type derived from the MIDI
	 *         parsed by this object at instantiation.
	 */
	public LinkedList<LinkedList<Integer>> getNoteOnsetSlicesDuplicatePitchesIncluded() {
		return note_onset_slices_duplicate_pitches_included;
	}

	/**
	 * Returns the note onset slices for the music passed to this object at
	 * instantiation, listed in the order that the slices occur temporally. The
	 * outer list index specifies the slice, and the inner list specifies the MIDI
	 * pitches in that slice, sorted from lowest pitch to highest pitch, and with
	 * duplicate pitches (in the same octave) removed. Pitches occurring very close
	 * to one another rhythmically are merged into the same slice, despite not being
	 * simultaneous. Only pitched notes are included (which is to say that Channel
	 * 10 unpitched instrument notes are excluded). Each slice of this type includes
	 * ONLY the notes starting in that slice, and does NOT include notes sustained
	 * from previous slices. Notes from all MIDI tracks and channels are grouped
	 * together. This list has the same number of slices and the same slice
	 * synchronization as the other slice data structures returned by the methods of
	 * this class.
	 * 
	 * @return The list of note onset slices of this type derived from the MIDI
	 *         parsed by this object at instantiation.
	 */
	public LinkedList<LinkedList<Integer>> getNoteOnsetSlicesOnlyNewOnsets() {
		return note_onset_slices_only_new_onsets;
	}

	/**
	 * Returns the note onset slices for the music passed to this object at
	 * instantiation, separated out by track (first array index) and by channel
	 * (second array index). The outer list index specifies the slice (the slices
	 * are listed in temporal order), and the inner list index specifies the MIDI
	 * pitches in that slice on that track and channel, sorted from lowest pitch to
	 * highest pitch, and with duplicate pitches (in the same octave) in the same
	 * track and channel removed. Pitches occurring very close to one another
	 * rhythmically are merged into the same slice, despite not being simultaneous.
	 * Only pitched notes are included (which is to say that Channel 10 unpitched
	 * instrument notes are excluded). Each slice of this type includes not only the
	 * notes starting in it, but also notes being sustained from previous slices in
	 * the same track and channel. If a note occurs in any track and channel, a
	 * matching (but potentially empty) slice will be created for every other track
	 * and channel. This list has the same number of slices and the same slice
	 * synchronization as the other slice data structures returned by the methods of
	 * this class.
	 * 
	 * @return The list of note onset slices of this type derived from the MIDI
	 *         parsed by this object at instantiation.
	 */
	public LinkedList<LinkedList<Integer>>[][] getNoteOnsetSlicesByTrackAndChannel() {
		return note_onset_slices_by_track_and_channel;
	}

	/**
	 * Returns the note onset slices for the music passed to this object at
	 * instantiation, separated out by track (first array index) and by channel
	 * (second array index). The outer list index specifies the slice (the slices
	 * are listed in temporal order), and the inner list index specifies the MIDI
	 * pitches in that slice on that track and channel, sorted from lowest pitch to
	 * highest pitch, and with duplicate pitches (in the same octave) in the same
	 * track and channel removed. Pitches occurring very close to one another
	 * rhythmically are merged into the same slice, despite not being simultaneous.
	 * Only pitched notes are included (which is to say that Channel 10 unpitched
	 * instrument notes are excluded). Each slice of this type includes ONLY the
	 * notes starting in it, and does NOT include notes being sustained from
	 * previous slices. If a note occurs in any track and channel, a matching (but
	 * potentially empty) slice will be created for every other track and channel.
	 * This list has the same number of slices and the same slice synchronization as
	 * the other slice data structures returned by the methods of this class.
	 * 
	 * @return The list of note onset slices of this type derived from the MIDI
	 *         parsed by this object at instantiation.
	 */
	public LinkedList<LinkedList<Integer>>[][] getNoteOnsetSlicesByTrackAndChannelOnlyNewOnsets() {
		return note_onset_slices_by_track_and_channel_only_new_onsets;
	}

	/**
	 * Returns note onset slices for the music passed to this object at
	 * instantiation, separated out by track (first array index) and by channel
	 * (second array index). The outer list index specifies the slice (the slices
	 * are listed in temporal order), and the inner list index specifies the MIDI
	 * pitches in that slice on that track and channel (in this case, the list of
	 * pitches will always be empty or hold only one pitch). Each slice of this type
	 * includes ONLY the note presumed to belong to the melody; if multiple notes
	 * occur simultaneously in the same slice (on the same MIDI track and channel),
	 * then all notes but the highest note in the track and channel's slice are
	 * removed from the list. Also, if the highest note is sustained from one note
	 * onset slice to the next, and is still the highest note in the second slice,
	 * then this is treated as if there is no change in melody, even if lower
	 * pitches in the same track and channel change (this will result in the second
	 * slice being left empty). Pitches occurring very close to one another
	 * rhythmically are merged into the same slice, despite not being simultaneous.
	 * Only pitched notes are included (which is to say that Channel 10 unpitched
	 * instrument notes are excluded). This list has the same number of slices and
	 * the same slice synchronization as the other slice data structures returned by
	 * the methods of this class.
	 * 
	 * @return The list of note onset slices of this type derived from the MIDI
	 *         parsed by this object at instantiation.
	 */
	public LinkedList<LinkedList<Integer>>[][] getNoteOnsetSlicesByTrackAndChannelMelodicLinesOnly() {
		return note_onset_slices_by_track_and_channel_only_melodic_lines;
	}

	/**
	 * Returns note onset slices for the music passed to this object at
	 * instantiation, separated out by track (first array index) and by channel
	 * (second array index). The outer list index specifies the slice (the slices
	 * are listed in temporal order), and the inner list index specifies the MIDI
	 * pitches in that slice on that track and channel (in this case, the list of
	 * pitches will always be empty or hold only one pitch). Each slice of this type
	 * includes ONLY the note presumed to belong to the melody; if multiple notes
	 * occur simultaneously in the same slice (on the same MIDI track and channel),
	 * then all notes but the highest note in the track and channel's slice are
	 * removed from the list. Unlike the slices returned by the
	 * getNoteOnsetSlicesByTrackAndChannelMelodicLinesOnly method, slices of this
	 * type include notes belonging to the melody that are held from previous
	 * slices. Pitches occurring very close to one another rhythmically are merged
	 * into the same slice, despite not being simultaneous. Only pitched notes are
	 * included (which is to say that Channel 10 unpitched instrument notes are
	 * excluded). This list has the same number of slices and the same slice
	 * synchronization as the other slice data structures returned by the methods of
	 * this class.
	 * 
	 * @return The list of note onset slices of this type derived from the MIDI
	 *         parsed by this object at instantiation.
	 */
	public LinkedList<LinkedList<Integer>>[][] getNoteOnsetSlicesByTrackAndChannelMelodicLinesOnlyHeldNotesIncluded() {
		return note_onset_slices_by_track_and_channel_only_melodic_lines_held_notes_included;
	}

	/**
	 * Returns note onset slices for the music passed to this object at
	 * instantiation, separated out by track (first array index) and by channel
	 * (second array index). The outer list index specifies the slice (the slices
	 * are listed in temporal order), and the inner list index specifies the MIDI
	 * pitches in that slice on that track and channel (in this case, the list of
	 * pitches will always be empty or hold only one pitch). Each slice of this type
	 * includes ONLY the lowest note sounding; if multiple notes occur
	 * simultaneously in the same slice (on the same MIDI track and channel), then
	 * all notes but the lowest note in the track and channel's slice are removed
	 * from the list. Slices of this type exclude notes that are held from previous
	 * slices, and only include notes whose onsets occur between the start and the
	 * end of that particular slice. Also, if the lowest note is sustained from one
	 * note onset slice to the next, and is still the lowest note in the second
	 * slice, then this is treated as if there is no change in bassline, even if
	 * higher pitches in the same track and channel change (this will result in the
	 * second slice being left empty). Pitches occurring very close to one another
	 * rhythmically are merged into the same slice, despite not being simultaneous.
	 * Only pitched notes are included (which is to say that Channel 10 unpitched
	 * instrument notes are excluded). This list has the same number of slices and
	 * the same slice synchronization as the other slice data structures returned by
	 * the methods of this class.
	 * 
	 * @return The list of note onset slices of this type derived from the MIDI
	 *         parsed by this object at instantiation.
	 */
	public LinkedList<LinkedList<Integer>>[][] getNoteOnsetSlicesByTrackAndChannelLowestPitchesOnly() {
		return note_onset_slices_by_track_and_channel_lowest_pitches_only;
	}

	/**
	 * Returns note onset slices for the music passed to this object at
	 * instantiation, separated out by track (first array index) and by channel
	 * (second array index). The outer list index specifies the slice (the slices
	 * are listed in temporal order), and the inner list index specifies the MIDI
	 * pitches in that slice on that track and channel (in this case, the list of
	 * pitches will always be empty or hold only one pitch). Each slice of this type
	 * includes ONLY the lowest note sounding; if multiple notes occur
	 * simultaneously in the same slice (on the same MIDI track and channel), then
	 * all notes but the lowest note in the track and channel's slice are removed
	 * from the list. Unlike the slices returned by the
	 * getNoteOnsetSlicesByTrackAndChannelLowestPitchesOnly method, slices of this
	 * type DO include notes belonging to the bassline that are held from previous
	 * slices. Pitches occurring very close to one another rhythmically are merged
	 * into the same slice, despite not being simultaneous. Only pitched notes are
	 * included (which is to say that Channel 10 unpitched instrument notes are
	 * excluded). This list has the same number of slices and the same slice
	 * synchronization as the other slice data structures returned by the methods of
	 * this class.
	 * 
	 * @return The list of note onset slices of this type derived from the MIDI
	 *         parsed by this object at instantiation.
	 */
	public LinkedList<LinkedList<Integer>>[][] getNoteOnsetSlicesByTrackAndChannelLowestPitchesOnlyHeldNotesIncluded() {
		return note_onset_slices_by_track_and_channel_lowest_pitches_only_held_notes_included;
	}

	/**
	 * Returns the note onset slices and note off slices for the music passed to
	 * this object at instantiation, listed in the order that the slices occur
	 * temporally. The outer list index specifies the slice, and the inner list
	 * specifies the MIDI pitches in that slice, sorted from lowest pitch to highest
	 * pitch, and with duplicate pitches (in the same octave) removed. Pitches
	 * occurring very close to one another rhythmically are merged into the same
	 * slice, despite not being simultaneous. Only pitched notes are included (which
	 * is to say that Channel 10 unpitched instrument notes are excluded). Each
	 * slice of this type includes not only the notes starting in it, but also notes
	 * being sustained from previous slices. Notes from all MIDI tracks and channels
	 * are grouped together. This list has the same number of slices and the same
	 * slice synchronization as the other slice data structures returned by the
	 * methods of this class.
	 * 
	 * @return The list of note onset slices of this type derived from the MIDI
	 *         parsed by this object at instantiation.
	 */
	public LinkedList<LinkedList<Integer>> getNoteOnsetAndNoteOffSlices() {
		return note_onset_slices_note_off_slices_included;
	}

	/**
	 * Returns the notes belonging to the melodic lines (defined here as the highest
	 * pitch in each note onset slice) in the music, separated out by track (first
	 * array index) and by channel (second array index). Each array entry is a list
	 * of NoteInfo objects in the order they occur, representing the melodic line on
	 * that track and channel.
	 * 
	 * @return The list of melodic notes in the MIDI parsed by this object at
	 *         instantiation, segregated by track (first array index) and channel
	 *         (second array index).
	 */
	public LinkedList<NoteInfo>[][] getMelodicNotesByTrackAndChannel() {
		return melodic_notes_by_track_and_channel;
	}

	/**
	 * Returns the structure containing the rhythmic values of the notes contained
	 * in note_onset_slices_by_track_and_channel_only_melodic_lines. Each rhythmic
	 * value specifies a tempo-independent note duration: each (quantized) duration
	 * is expressed as a fraction of a quarter note (e.g. a value of 0.5 corresponds
	 * to the duration of an eighth note). The possible (rhythmically quantized)
	 * values are 0.125, 0.25, 0.33333333, 0.5, 0.66666667, 0.75, 1.0, 2.0, 3.0,
	 * 4.0, 6.0, 8.0, 10.0 and 12.0. Like the
	 * note_onset_slices_by_track_and_channel_only_melodic_lines field, the rhythmic
	 * values are separated out by track (first array index) and by channel (second
	 * array index). The outer list index specifies the slice (the slices are listed
	 * in temporal order), and the inner list specifies the rhythmic value of the
	 * note presumed to belong to the melody in that slice on that track and channel
	 * (the list of will always be empty or hold only one rhythmic value). This
	 * structure excludes rhythmic values of notes belonging to the melody that are
	 * held from previous slices. The list for every track and channel has the same
	 * number of slices and the same slice synchronization as all varieties of note
	 * onset slice.
	 * 
	 * @return The quantized rhythmic values of the melodic notes in the MIDI parsed
	 *         by this object at instantiation, segregated by track and channel.
	 */
	public LinkedList<LinkedList<Double>>[][] getRhythmicValueSlicesByTrackAndChannelOnlyMelodicLines() {
		return rhythmic_value_slices_by_track_and_channel_only_melodic_lines;
	}

	/**
	 * Returns the structure containing the smallest rhythmic value of each onset
	 * slice in note_onset_slices_by_track_and_channel_only_melodic_lines. Each
	 * rhythmic value specifies a tempo-independent note duration: each (quantized)
	 * duration is expressed as a fraction of a quarter note (e.g. a value of 0.5
	 * corresponds to the duration of an eighth note). The supported (rhythmically
	 * quantized) values are 0.125, 0.25, 0.33333333, 0.5, 0.66666667, 0.75, 1.0,
	 * 2.0, 3.0, 4.0, 6.0, 8.0, 10.0 and 12.0. The outer list index specifies the
	 * slice (the slices are listed in temporal order), and the inner list specifies
	 * the rhythmic value of the note presumed to belong to the melody in that slice
	 * on that track and channel (the list of will always be empty or hold only one
	 * rhythmic value). This structure excludes rhythmic values of notes belonging
	 * to the melody that are held from previous slices. The list for every track
	 * and channel has the same number of slices and the same slice synchronization
	 * as all varieties of note onset slice.
	 * 
	 * @return The minimum quantized rhythmic value of the melodic notes in the MIDI
	 *         of each onset slice
	 */
	public LinkedList<Double> getSmallestRhythmicValueByOnsetSlice() {
		return smallest_rhythmic_value_by_onset_and_note_off_slice;
	}

	/**
	 * Returns the basic note onset slices (of the type returned by the
	 * getNoteOnsetSlices() method) for the music passed to this object at
	 * instantiation, but where the values in a slice indicate pitch class rather
	 * than pitch (i.e. octaves are collapsed). Slices are listed in the order that
	 * they occur temporally. The outer list index specifies the slice, and the
	 * inner list index specifies the pitch classes in that slice, sorted from
	 * lowest pitch class to highest pitch class, and with duplicate pitch classes
	 * removed. Pitches occurring very close to one another rhythmically are merged
	 * into the same slice, despite not being simultaneous. Only pitched notes are
	 * included (which is to say that Channel 10 unpitched instrument notes are
	 * excluded). Each slice of this type includes not only the notes starting in
	 * it, but also notes being sustained from previous slices. Notes from all MIDI
	 * tracks and channels are grouped together. This list has the same number of
	 * slices and the same slice synchronization as the other slice data structures
	 * returned by the methods of this class.
	 * 
	 * @return The list of note onset slices in the MIDI parsed by this object at
	 *         instantiation. Values in each slice indicate unique pitch class
	 *         rather than MIDI pitch. A value of 0 corresponds to C, 1 to C#/Db,
	 *         etc.).
	 */
	public LinkedList<LinkedList<Integer>> getNoteOnsetSlicesUsingPitchClasses() {
		LinkedList<LinkedList<Integer>> result = new LinkedList<>();

		for (int slice = 0; slice < note_onset_slices.size(); slice++) {
			LinkedList<Integer> onset_slice = new LinkedList<>();
			result.add(onset_slice);
			for (int i = 0; i < note_onset_slices.get(slice).size(); i++) {
				int pitch_class = note_onset_slices.get(slice).get(i) % 12;
				if (!onset_slice.contains(pitch_class)) // Check pitch class added is not a duplicate
					onset_slice.add(pitch_class);
			}

			// Sort slice by pitch class
			onset_slice.sort((s1, s2) -> s1.compareTo(s2));
		}

		return result;
	}

	/**
	 * Returns the note onset slices of the type returned by the
	 * getNoteOnsetSlicesOnlyNewOnsets() method for the music passed to this object
	 * at instantiation, but where the values in a slice indicate pitch class rather
	 * than pitch (i.e. octaves are collapsed). The outer list index specifies the
	 * slice, and the inner list specifies the pitch classes in that slice, sorted
	 * from lowest pitch class to highest pitch class, and with duplicate pitch
	 * classes removed. Pitches occurring very close to one another rhythmically are
	 * merged into the same slice, despite not being simultaneous. Only pitched
	 * notes are included (which is to say that Channel 10 unpitched instrument
	 * notes are excluded). Each slice of this type includes ONLY the notes starting
	 * in that slice, and does NOT include notes sustained from previous slices.
	 * Notes from all MIDI tracks and channels are grouped together. This list has
	 * the same number of slices and the same slice synchronization as the other
	 * slice data structures returned by the methods of this class.
	 * 
	 * @return The list of note onset slices in the MIDI parsed by this object at
	 *         instantiation. Values in each slice indicate unique pitch class
	 *         rather than MIDI pitch. A value of 0 corresponds to C, 1 to C#/Db,
	 *         etc.).
	 */
	public LinkedList<LinkedList<Integer>> getNoteOnsetSlicesOnlyNewOnsetsUsingPitchClasses() {
		LinkedList<LinkedList<Integer>> result = new LinkedList<>();

		for (int slice = 0; slice < note_onset_slices_only_new_onsets.size(); slice++) {
			LinkedList<Integer> onset_slice = new LinkedList<>();
			result.add(onset_slice);
			for (int i = 0; i < note_onset_slices_only_new_onsets.get(slice).size(); i++) {
				int pitch_class = note_onset_slices_only_new_onsets.get(slice).get(i) % 12;
				if (!onset_slice.contains(pitch_class)) // Check pitch class added is not a duplicate
					onset_slice.add(pitch_class);
			}

			// Sort slice by pitch class
			onset_slice.sort((s1, s2) -> s1.compareTo(s2));
		}

		return result;
	}

	/**
	 * Returns the note onset slices of the type returned by the
	 * getNoteOnsetSlicesByTrackAndChannel() method for the music passed to this
	 * object at instantiation, but where the values in a slice indicate pitch class
	 * rather than pitch (i.e. octaves are collapsed). The outer list index
	 * specifies the slice (the slices are listed in temporal order), and the inner
	 * list index specifies the pitch classes in that slice on that track and
	 * channel, sorted from lowest pitch class to highest pitch class, and with
	 * duplicate pitch classes in the same track and channel removed. Pitches
	 * occurring very close to one another rhythmically are merged into the same
	 * slice, despite not being simultaneous. Only pitched notes are included (which
	 * is to say that Channel 10 unpitched instrument notes are excluded). Each
	 * slice of this type includes not only the notes starting in it, but also notes
	 * being sustained from previous slices in the same track and channel. If a note
	 * occurs in any track and channel, a matching (but potentially empty) slice
	 * will be created for every other track and channel. This list has the same
	 * number of slices and the same slice synchronization as the other slice data
	 * structures returned by the methods of this class.
	 * 
	 * @return The list of note onset slices in the MIDI parsed by this object at
	 *         instantiation. Values in each slice indicate unique pitch class
	 *         rather than MIDI pitch. A value of 0 corresponds to C, 1 to C#/Db,
	 *         etc.).
	 */
	public LinkedList<LinkedList<Integer>>[][] getNoteOnsetSlicesByTrackAndChannelUsingPitchClasses() {
		LinkedList<LinkedList<Integer>>[][] result = new LinkedList[note_onset_slices_by_track_and_channel.length][NUMBER_OF_MIDI_CHANNELS];

		for (int n_track = 0; n_track < note_onset_slices_by_track_and_channel.length; n_track++)
			for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++) {
				result[n_track][chan] = new LinkedList<>();
				for (int slice = 0; slice < note_onset_slices_by_track_and_channel[n_track][chan].size(); slice++) {
					LinkedList<Integer> onset_slice = new LinkedList<>();
					result[n_track][chan].add(onset_slice);
					for (int i = 0; i < note_onset_slices_by_track_and_channel[n_track][chan].get(slice).size(); i++) {
						int pitch_class = note_onset_slices_by_track_and_channel[n_track][chan].get(slice).get(i) % 12;
						if (!onset_slice.contains(pitch_class)) // Check pitch class added is not a duplicate
							onset_slice.add(pitch_class);
					}

					// Sort slice by pitch class
					onset_slice.sort((s1, s2) -> s1.compareTo(s2));
				}
			}

		return result;
	}

	/**
	 * Returns the note onset slices of the type returned by the
	 * getNoteOnsetSlicesByTrackAndChannelOnlyNewOnsets() method for the music
	 * passed to this object at instantiation, but where the values in a slice
	 * indicate pitch class rather than pitch (i.e. octaves are collapsed). The
	 * outer list index specifies the slice (the slices are listed in temporal
	 * order), and the inner list index specifies the pitch classes in that slice on
	 * that track and channel, sorted from lowest pitch class to highest pitch
	 * class, and with duplicate pitch classes in the same track and channel
	 * removed. Pitches occurring very close to one another rhythmically are merged
	 * into the same slice, despite not being simultaneous. Only pitched notes are
	 * included (which is to say that Channel 10 unpitched instrument notes are
	 * excluded). Each slice of this type includes ONLY the notes starting in it,
	 * and does NOT notes being sustained from previous slices. If a note occurs in
	 * any track and channel, a matching (but potentially empty) slice will be
	 * created for every other track and channel. This list has the same number of
	 * slices and the same slice synchronization as the other slice data structures
	 * returned by the methods of this class.
	 * 
	 * @return The list of note onset slices in the MIDI parsed by this object at
	 *         instantiation. Values in each slice indicate unique pitch class
	 *         rather than MIDI pitch. A value of 0 corresponds to C, 1 to C#/Db,
	 *         etc.).
	 */
	public LinkedList<LinkedList<Integer>>[][] getNoteOnsetSlicesByTrackAndChannelOnlyNewOnsetsUsingPitchClasses() {
		LinkedList<LinkedList<Integer>>[][] result = new LinkedList[note_onset_slices_by_track_and_channel_only_new_onsets.length][NUMBER_OF_MIDI_CHANNELS];

		for (int n_track = 0; n_track < note_onset_slices_by_track_and_channel_only_new_onsets.length; n_track++)
			for (int chan = 0; chan < NUMBER_OF_MIDI_CHANNELS; chan++) {
				result[n_track][chan] = new LinkedList<>();
				for (int slice = 0; slice < note_onset_slices_by_track_and_channel_only_new_onsets[n_track][chan]
						.size(); slice++) {
					LinkedList<Integer> onset_slice = new LinkedList<>();
					result[n_track][chan].add(onset_slice);
					for (int i = 0; i < note_onset_slices_by_track_and_channel_only_new_onsets[n_track][chan].get(slice)
							.size(); i++) {
						int pitch_class = note_onset_slices_by_track_and_channel_only_new_onsets[n_track][chan]
								.get(slice).get(i) % 12;
						if (!onset_slice.contains(pitch_class)) // Check pitch class added is not a duplicate
							onset_slice.add(pitch_class);
					}

					// Sort slice by pitch class
					onset_slice.sort((s1, s2) -> s1.compareTo(s2));
				}
			}

		return result;
	}

	/**
	 * Check to see if the specified pitch is found in the specified note onset
	 * slice for the specified track and channel. True is only returned if the pitch
	 * is present as a new attack in that slice, not if it is only sustained from a
	 * previous slice.
	 *
	 * @param pitch       The pitch to check for.
	 * @param slice_index The index of the onset slice to check.
	 * @param track       The MIDI track of the onset slice to check.
	 * @param channel     The MIDI channel of the onset slice to check.
	 * @return True if the specified pitch is found in the specified note onset
	 *         slice as a new note attack.
	 */
	public boolean isPitchInSliceNewOnset(int pitch, int slice_index, int track, int channel) {
		if (note_onset_slices_by_track_and_channel_only_new_onsets[track][channel].get(slice_index).isEmpty())
			return false;
		else
			return note_onset_slices_by_track_and_channel_only_new_onsets[track][channel].get(slice_index)
					.contains(pitch);
	}

	/**
	 * Check to see if the specified note onset slice in the specified track and
	 * channel contains the note attack for the highest pitch sounding in that track
	 * and channel at that moment. False will be returned if the highest note is
	 * being sustained from a previous note onset for that track and channel.
	 * 
	 * @param slice_index The index of the onset slice to check.
	 * @param track       The MIDI track of the onset slice to check.
	 * @param channel     The MIDI channel of the onset slice to check.
	 * @return True only if the highest pitch sounding in the specified slice is
	 *         present in that slice as a new attack, and not as a note sustained
	 *         from a previous slice.
	 */
	public boolean isHighestPitchInSliceNewOnset(int slice_index, int track, int channel) {
		if (note_onset_slices_by_track_and_channel[track][channel].get(slice_index).isEmpty())
			return false;
		else {
			int index_of_highest_pitch = note_onset_slices_by_track_and_channel[track][channel].get(slice_index).size()
					- 1;
			int highest_pitch = note_onset_slices_by_track_and_channel[track][channel].get(slice_index)
					.get(index_of_highest_pitch);
			return note_onset_slices_by_track_and_channel_only_new_onsets[track][channel].get(slice_index)
					.contains(highest_pitch);
		}
	}
}