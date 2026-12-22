package jsymbolic2.features.sonority;

import javax.sound.midi.*;
import ace.datatypes.FeatureDefinition;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import jsymbolic2.featureutils.MIDIFeatureExtractor;
import jsymbolic2.featureutils.VerticalSonorityContainer.triad_inversion;

import static jsymbolic2.featureutils.VerticalSonorityContainer.isTriad;
import static jsymbolic2.featureutils.VerticalSonorityContainer.getTriadInversion;

import jsymbolic2.processing.MIDIIntermediateRepresentations;
import mckay.utilities.staticlibraries.MathAndStatsMethods;

/**
 * Contains the percentage of chromatic sonority transitions that portray specific changes
 * between triad types and inversions. Returns an array with 36 elements. Dos noet
 * distinguish between minor triads and major triads, but does distinguish between inversions.
 * Also categorizes non-triads into those that have too few or too many different pitches to
 * be triads, as well as those with a correct number of pitches, but that are considered
 * dissonant, i.e. they don't contain the correct intervals to be a consonant triad. The first
 * six elements therefore contain the percentage of sonority changes that go from a triad in
 * root position to another triad in root position, a triad in first inversion, a triad in
 * second inversion, a non-triad due to dissonance, a non-triad due to not having enough
 * different pitches and a non-triad due to having too many different pitches in that order.
 * The next six (els. 6 through 11) contain the percentage of those that transition from a
 * first inversion triad to the same order of sonorities and so on. Schematically:
 * 
 *                   [r -> r, r -> 1, r -> 2, r -> D, r -> S, r -> L]
 *                   [1 -> r, 1 -> 1, 1 -> 2, 1 -> D, 1 -> S, 1 -> L]
 *     Triad invs. = [2 -> r, 2 -> 1, 2 -> 2, 2 -> D, 2 -> S, 2 -> L]
 *                   [D -> r, D -> 1, D -> 2, D -> D, D -> S, D -> L]
 *                   [S -> r, S -> 1, S -> 2, S -> D, S -> S, S -> L]
 *                   [L -> r, L -> 1, L -> 2, L -> D, L -> S, L -> L]
 * 
 * Where r stands for triad in root position, 1 for triad in first inversion, 2 for triad in
 * second inversion, D for non-triad due to dissonance, S for non-triad due to not having
 * enough different pitches and L for non-triad due to having too many different pitches
 * 
 * @author Jasper Teunen
 */
public class TransitionsBetweenDiatonicTriadInversionFeature
		extends MIDIFeatureExtractor {
	/*
	 * CONSTRUCTOR
	 ******************************************************************************************/

	/**
	 * Basic constructor that sets the values of the fields inherited from this
	 * class' superclass.
	 */
	public TransitionsBetweenDiatonicTriadInversionFeature() {
		String name = "Transitions Between Triad Inversions (Diatonic)";
		String code = "Son-94";
		String description = "Contains the percentage of diatonic sonority transitions that portray specific changes between triad types and inversions.";
		boolean is_sequential = true;
		int dimensions = 36;
		definition = new FeatureDefinition(name, code, description, is_sequential, dimensions,
				jsymbolic2.Main.SOFTWARE_NAME_AND_VERSION);
		dependencies = null;
		offsets = null;
		is_default = true;
		is_secure = true;
	}

	/*
	 * PUBLIC METHODS
	 ***************************************************************************************/

	/**
	 * Extract this feature from the given sequence of MIDI data and its associated
	 * information.
	 *
	 * @param sequence             The MIDI data to extract the feature from.
	 * @param sequence_info        Additional data already extracted from the the
	 *                             MIDI sequence.
	 * @param other_feature_values The values of other features that may be needed
	 *                             to calculate this feature.
	 *                             The order and offsets of these features must be
	 *                             the same as those returned
	 *                             by this class' getDependencies and
	 *                             getDependencyOffsets methods,
	 *                             respectively. The first indice indicates the
	 *                             feature/window, and the
	 *                             second indicates the value.
	 * @return The extracted feature value(s).
	 * @throws Exception Throws an informative exception if the feature cannot be
	 *                   calculated.
	 */
	@Override
	public double[] extractFeature(Sequence sequence,
			MIDIIntermediateRepresentations sequence_info,
			double[][] other_feature_values)
			throws Exception {
		double[] result = new double[36];
		Arrays.fill(result, 0);
		if (sequence_info != null) {
			HashMap<int[][], Integer> trans_map = sequence_info.sonority_transition_histogram_diatonic_simple;

			for (Map.Entry<int[][], Integer> transition : trans_map.entrySet()) {
				// Get number of notes in both sonorities of transition
				int[] son_before = transition.getKey()[0];
				int[] son_after = transition.getKey()[1];
				int size_before = (int) Arrays.stream(son_before).filter(num -> num != -1).count();
				int size_after = (int) Arrays.stream(son_after).filter(num -> num != -1).count();

				int type_before;
				int type_after;

				// minimum size of triad is 3 by definition
				// maximum size of triad is 4: root, third, fifth, octave as this feature uses
				// simple intervals
				if (size_before < 3) type_before = 4;
				else if (size_before > 4) type_before = 5;
				else {
					triad_inversion triad_inv = getTriadInversion(Arrays.copyOfRange(son_before, 1, 5), false);
					if (isTriad(Arrays.copyOfRange(son_before, 1, 5), false))
						switch (triad_inv) {
							case root: type_before = 0; break;
							case first: type_before = 1; break;
							case second: type_before = 2; break;
							default: type_before = -1; break;
						}
					else { // get true size by subtracting 1 if octave is present
						int true_size = size_before - (int) Arrays.stream(son_before).filter(num -> num == 8).count();
						switch (true_size) {
							case 2: type_before = 4; break;
							case 3: type_before = 3; break;
							case 4: type_before = 5; break;
							default: type_before = -1; break;
						}
					}
				}

				// minimum size of triad is 3 by definition
				// maximum size of triad is 4: root, third, fifth, octave as this feature uses
				// simple intervals
				if (size_after < 3) type_after = 4;
				else if (size_after > 4) type_after = 5;
				else {
					triad_inversion triad_inv = getTriadInversion(Arrays.copyOfRange(son_after, 1, 5), false);
					if (isTriad(Arrays.copyOfRange(son_after, 1, 5), false))
						switch (triad_inv) {
							case root: type_after = 0; break;
							case first: type_after = 1; break;
							case second: type_after = 2; break;
							default: type_after = -1; break;
						}
					else { // get true size by subtracting 1 if octave is present
						int true_size = size_after - (int) Arrays.stream(son_after).filter(num -> num == 8).count();
						switch (true_size) {
							case 2: type_after = 4; break;
							case 3: type_after = 3; break;
							case 4: type_after = 5; break;
							default: type_after = -1; break;
						}
					}
				}

				if (type_before > -1 && type_after > -1)
					result[6 * type_before + type_after] += transition.getValue();
			}

			result = MathAndStatsMethods.normalize(result);

			// for debugging
			// System.out.println("Transitions between diatonic triad inversion:");
			// for (int i = 0; i < 36; i += 6)
			// 	System.out.println(Arrays.stream(result, i, i + 6)
			// 		.mapToObj(v -> "%.4f".formatted(v))
			// 		.collect(Collectors.joining(" ")));

		}
		return result;
	}
}
