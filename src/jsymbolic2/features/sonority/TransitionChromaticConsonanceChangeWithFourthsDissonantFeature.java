package jsymbolic2.features.sonority;

import javax.sound.midi.*;
import ace.datatypes.FeatureDefinition;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import jsymbolic2.featureutils.MIDIFeatureExtractor;
import static jsymbolic2.featureutils.VerticalSonorityContainer.containsAnyOf;
import jsymbolic2.processing.MIDIIntermediateRepresentations;
import mckay.utilities.staticlibraries.MathAndStatsMethods;

/**
 * Contains the percentage of chromatic sonority transitions that portray
 * specific changes in consonance with fourths considered dissonant. Returns an
 * array with four elements. The first value contains the percentage of sonority
 * changes that go from a consonant sonority to a consonant sonority. The second
 * value contains the percentage of those that go from consonant to dissonant.
 * The third goes drom dissonant to consonant and the fourth from dissonant to
 * dissonant. Schematically:
 *
 * 											[cons -> cons, cons -> diss]
 * Transition chromatic consonance change = [diss -> cons, diss -> diss]
 * 
 * @author Jasper Teunen
 */
public class TransitionChromaticConsonanceChangeWithFourthsDissonantFeature
		extends MIDIFeatureExtractor {
	/*
	 * CONSTRUCTOR
	 ******************************************************************************************/

	/**
	 * Basic constructor that sets the values of the fields inherited from this
	 * class' superclass.
	 */
	public TransitionChromaticConsonanceChangeWithFourthsDissonantFeature() {
		String name = "Transition Chromatic Consonance Change (Fourths Dissonant)";
		String code = "Son-81";
		String description = "Contains the percentage of chromatic sonority transitions that portray specific changes in consonance with fourths considered dissonant. Returns an array with four elements.";
		boolean is_sequential = true;
		int dimensions = 4;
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
		double[] result = new double[4];
		Arrays.fill(result, 0);
		if (sequence_info != null) {
			HashMap<int[][], Integer> trans_map = sequence_info.sonority_transition_histogram_chromatic_simple;

			for (Map.Entry<int[][], Integer> transition : trans_map.entrySet()) {
				// Get number of notes in both sonorities of transition
				int size_before = (int) Arrays.stream(transition.getKey()[0]).filter(num -> num != -1).count();
				int size_after = (int) Arrays.stream(transition.getKey()[1]).filter(num -> num != -1).count();

				// Only count sonorities that contain at least 2 notes.
				if(size_before < 2 || size_after < 2) continue;

				int[] diss_intervals = new int[] {1, 2, 5, 6, 10, 11};

				// Whas the sonority before the translation dissonant?
				boolean diss_before = containsAnyOf(Arrays.copyOfRange(transition.getKey()[0], 1, 5), 
					diss_intervals);
				// Whas the sonority after the translation dissonant?
				boolean diss_after = containsAnyOf(Arrays.copyOfRange(transition.getKey()[1], 1, 5), 
					diss_intervals);

				if (!diss_before && !diss_after) result[0] += transition.getValue();
				else if (!diss_before && diss_after) result[1] += transition.getValue();
				else if (diss_before && !diss_after) result[2] += transition.getValue();
				else if (diss_before && diss_after) result[3] += transition.getValue();
			}

			result = MathAndStatsMethods.normalize(result);
		}
		return result;
	}
}
