package jsymbolic2.features.sonority;

import javax.sound.midi.*;
import ace.datatypes.FeatureDefinition;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import jsymbolic2.featureutils.MIDIFeatureExtractor;
import jsymbolic2.featureutils.VerticalSonorityContainer.TriadData;
import jsymbolic2.featureutils.VerticalSonorityContainer.triad_type;

import static jsymbolic2.featureutils.VerticalSonorityContainer.getTriadData;

import jsymbolic2.processing.MIDIIntermediateRepresentations;
import mckay.utilities.staticlibraries.MathAndStatsMethods;

/**
 * Contains the percentage of chromatic sonority transitions that portray
 * specific changes between triad types and inversions. Returns an array with 81
 * elements. Distinguishes between minor triads and major triads, as well as
 * their inversions. Also categorizes non-triads into those that have too few or
 * too many different pitches to be triads, as well as those with a correct
 * number of pitches, but that are considered dissonant, i.e. they don't contain
 * the correct intervals to be a major or minor triad. The first nine elements
 * therefore contain the percentage of sonority changes that go from a minor
 * triad in root position to another minor triad in root position, a minor triad
 * in first inversion, a minor triad in second inversion, a major triad in root
 * position, a major triad in first inversion, a major triad in second
 * inversion, a non-triad due to dissonance, a non-triad due to not having
 * enough different pitches and a non-triad due to having too many different
 * pitches in that order. The next nine (els. 9 through 17) contain the
 * percentage of those that transition from a minor triad in first inversion to
 * the same order of sonorities and so on. Schematically:
 * 
 * 				 [mr -> mr, mr -> m1, mr -> m2, mr -> Mr, mr -> M1, mr -> M2, mr -> D , mr -> S , mr -> L ]
 * 				 [m1 -> mr, m1 -> m1, m1 -> m2, m1 -> Mr, m1 -> M1, m1 -> M2, m1 -> D , m1 -> S , m1 -> L ]
 * 				 [m2 -> mr, m2 -> m1, m2 -> m2, m2 -> Mr, m2 -> M1, m2 -> M2, m2 -> D , m2 -> S , m2 -> L ]
 * 				 [Mr -> mr, Mr -> m1, Mr -> m2, Mr -> Mr, Mr -> M1, Mr -> M2, Mr -> D , Mr -> S , Mr -> L ]
 * Triad invs. = [M1 -> mr, M1 -> m1, M1 -> m2, M1 -> Mr, M1 -> M1, M1 -> M2, M1 -> D , M1 -> S , M1 -> L ]
 * 				 [M2 -> mr, M2 -> m1, M2 -> m2, M2 -> Mr, M2 -> M1, M2 -> M2, M2 -> D , M2 -> S , M2 -> L ]
 * 				 [D  -> mr, D  -> m1, D  -> m2, D  -> Mr, D  -> M1, D  -> M2, D  -> D , D  -> S , D  -> L ]
 * 				 [S  -> mr, S  -> m1, S  -> m2, S  -> Mr, S  -> M1, S  -> M2, S  -> D , S  -> S , S  -> L ]
 * 				 [L  -> mr, L  -> m1, L  -> m2, L  -> Mr, L  -> M1, L  -> M2, L  -> D , L  -> S , L  -> L ]
 * 
 * Where mr stands for minor triad in root position, m1 for minor triad in first
 * inversion, m2 for minor triad in second inversion, Mr for major triad in root
 * position, M1 for major triad in first inversion, M2 for major triad in second
 * inversion, D for non-triad due to dissonance, S for non-triad due to not
 * having enough different pitches and L for non-triad due to having too many
 * different pitches
 * 
 * @author Jasper Teunen
 */
public class TransitionsBetweenChromaticTriadInversionFeature
		extends MIDIFeatureExtractor {
	/*
	 * CONSTRUCTOR
	 ******************************************************************************************/

	/**
	 * Basic constructor that sets the values of the fields inherited from this
	 * class' superclass.
	 */
	public TransitionsBetweenChromaticTriadInversionFeature() {
		String name = "Transitions Between Triad Inversions (Chromatic)";
		String code = "Son-93";
		String description = "Contains the percentage of chromatic sonority transitions that portray specific changes between triad types and inversions.";
		boolean is_sequential = true;
		int dimensions = 81;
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
		double[] result = new double[81];
		Arrays.fill(result, 0);
		if (sequence_info != null) {
			HashMap<int[][], Integer> trans_map = sequence_info.sonority_transition_histogram_chromatic_simple;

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
				if (size_before < 3) type_before = 7;
				else if (size_before > 4) type_before = 8;
				else {
					TriadData triad_data = getTriadData(Arrays.copyOfRange(son_before, 1, 5), true);
					if (triad_data.type() != triad_type.none)
						switch (triad_data.inversion()) {
							case root: if (triad_data.type() == triad_type.minor) type_before = 0;
								else type_before = 3; break;
							case first: if (triad_data.type() == triad_type.minor) type_before = 1;
								else type_before = 4; break;
							case second: if (triad_data.type() == triad_type.minor) type_before = 2;
								else type_before = 5; break;
							default: type_before = -1; break;
						}
					else { // get true size by subtracting 1 if octave is present
						int true_size = size_before - (int) Arrays.stream(son_before).filter(num -> num == 12).count();
						switch (true_size) {
							case 2: type_before = 7; break;
							case 3: type_before = 6; break;
							case 4: type_before = 8; break;
							default: type_before = -1; break;
						}
					}
				}

				// minimum size of triad is 3 by definition
				// maximum size of triad is 4: root, third, fifth, octave as this feature uses
				// simple intervals
				if (size_after < 3) type_after = 7;
				else if (size_after > 4) type_after = 8;
				else {
					TriadData triad_data = getTriadData(Arrays.copyOfRange(son_after, 1, 5), true);
					if (triad_data.type() != triad_type.none)
						switch (triad_data.inversion()) {
							case root: if (triad_data.type() == triad_type.minor) type_after = 0;
								else type_after = 3; break;
							case first: if (triad_data.type() == triad_type.minor) type_after = 1;
								else type_after = 4; break;
							case second: if (triad_data.type() == triad_type.minor) type_after = 2;
								else type_after = 5; break;
							default: type_after = -1; break;
						}
					else {
						// get true size by subtracting 1 if octave is present
						int true_size = size_after - (int) Arrays.stream(son_after).filter(num -> num == 12).count();
						switch (true_size) {
							case 2: type_after = 7; break;
							case 3: type_after = 6; break;
							case 4: type_after = 8; break;
							default: type_after = -1; break;
						}
					}
				}

				if (type_before > -1 && type_after > -1)
					result[9 * type_before + type_after] += transition.getValue();
			}

			result = MathAndStatsMethods.normalize(result);

			// for debugging
			// System.out.println("Transitions between chromatic triad inversion:");
			// for (int i = 0; i < 81; i += 9)
			// 	System.out.println(Arrays.stream(result, i, i + 9)
			// 		.mapToObj(v -> "%.4f".formatted(v))
			// 		.collect(Collectors.joining(" ")));

		}
		return result;
	}
}
