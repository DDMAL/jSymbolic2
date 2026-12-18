package jsymbolic2.features.sonority;

import javax.sound.midi.*;
import ace.datatypes.FeatureDefinition;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import jsymbolic2.featureutils.MIDIFeatureExtractor;
import static jsymbolic2.featureutils.VerticalSonorityContainer.containsAnyOf;
import static jsymbolic2.featureutils.VerticalSonorityContainer.containsOnly;
import jsymbolic2.processing.MIDIIntermediateRepresentations;
import mckay.utilities.staticlibraries.MathAndStatsMethods;

/**
 * Contains the percentage of chromatic sonority transitions that portray
 * specific changes in consonance with fourths considered consonant. Returns an
 * array with 25 elements. Distinguishes between types of consonances and tracks
 * transitions to and from rests and unisons. The first five elements contain
 * the percentage of sonority changes that go from a perfect consonant sonority
 * to another perfect consonance, an imperfect consonance, a dissonance, a rest
 * and a unison in that order. The next five (els. 5, 6, 7, 8 and 9) contain the
 * percentage of those that go from an imperfect consonance to the same order of
 * sonorities and so on. Schematically:
 * 
 * 							[pcon -> pcon, pcon -> icon, pcon -> diss, pcon -> rest, pcon -> unis]
 * 							[icon -> pcon, icon -> icon, icon -> diss, icon -> rest, icon -> unis]
 * Consonance type change = [diss -> pcon, diss -> icon, diss -> diss, diss -> rest, diss -> unis]
 * 							[rest -> pcon, rest -> icon, rest -> diss, rest -> rest, rest -> unis]
 * 							[unis -> pcon, unis -> icon, unis -> diss, unis -> rest, unis -> unis]
 * 
 * @author Jasper Teunen
 */
public class TransitionChromaticConsonanceTypeChangeWithFourthsConsonantFeature
		extends MIDIFeatureExtractor {
	/*
	 * CONSTRUCTOR
	 ******************************************************************************************/

	/**
	 * Basic constructor that sets the values of the fields inherited from this
	 * class' superclass.
	 */
	public TransitionChromaticConsonanceTypeChangeWithFourthsConsonantFeature() {
		String name = "Transition Chromatic Consonance Type Change (Fourths Consonant)";
		String code = "Son-84";
		String description = "Contains the percentage of chromatic sonority transitions that portray specific changes in consonance with fourths considered consonant. Returns an array with 25 elements. Distinguishes between types of consonances and tracks transitions to and from rests and unisons.";
		boolean is_sequential = true;
		int dimensions = 25;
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
		double[] result = new double[25];
		Arrays.fill(result, 0);
		if (sequence_info != null) {
			HashMap<int[][], Integer> trans_map = sequence_info.sonority_transition_histogram_chromatic_simple;

			for (Map.Entry<int[][], Integer> transition : trans_map.entrySet()) {
				// Get number of notes in both sonorities of transition
				int size_before = (int) Arrays.stream(transition.getKey()[0]).filter(num -> num != -1).count();
				int size_after = (int) Arrays.stream(transition.getKey()[1]).filter(num -> num != -1).count();

				// Get interval contents of both sonorities
				int[] ints_before = Arrays.copyOfRange(transition.getKey()[0], 1, 5);
				int[] ints_after = Arrays.copyOfRange(transition.getKey()[1], 1, 5);

				int[] diss_intervals = new int[] { 1, 2, 6, 10, 11 };

				int[] p_cons_intervals = new int[] { 5, 7, 12 };

				int type_before = -1;
				int type_after = -1;

				if (size_before == 0) type_before = 3; // rest
				else if (size_before == 1) type_before = 4; // unison
				// if not rest or unison, see if dissonant
				else {
					boolean diss_before = containsAnyOf(ints_before, diss_intervals);
					if (diss_before) type_before = 2; // dissonance
					// if not dissonant, test type of consonance
					else {
						boolean pcons_before = containsOnly(ints_before, p_cons_intervals);
						if (pcons_before) type_before = 0; // perfect consonance
						else type_before = 1; // imperfect consonance
					}
				}

				if (size_after == 0) type_after = 3; // rest
				else if (size_after == 1) type_after = 4; // unison
				// if not rest or unison, see if dissonant
				else {
					boolean diss_after = containsAnyOf(ints_after, diss_intervals); // sonority after
					if (diss_after) type_after = 2; // dissonance
					// if not dissonant, test type of consonance
					else {
						boolean pcons_after = containsOnly(ints_after, p_cons_intervals);
						if (pcons_after) type_after = 0; // perfect consonance
						else type_after = 1; // imperfect consonance
					}
				}

				result[5*type_before + type_after] += transition.getValue();
			}

			// normalize over the entire matrix
			// result = MathAndStatsMethods.normalize(result);

			// normalize over individual rows
			for (int i = 0; i < result.length; i+= 5) {
				double[] normalized_row = MathAndStatsMethods.normalize(Arrays.copyOfRange(result, i, i+5));
				System.arraycopy(normalized_row, 0, result, i, 5);
			}
		}
		return result;
	}
}
