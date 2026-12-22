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
 * 
 * 
 * @author Jasper Teunen
 */
public class TransitionsWithSpecificChromaticIntevalsFeature
		extends MIDIFeatureExtractor {
	/*
	 * CONSTRUCTOR
	 ******************************************************************************************/

	/**
	 * Basic constructor that sets the values of the fields inherited from this
	 * class' superclass.
	 */
	public TransitionsWithSpecificChromaticIntevalsFeature() {
		String name = "Transition Between Sonorities Containing Specific Intervals (Chromatic)";
		String code = "Son-101";
		String description = "";
		boolean is_sequential = true;
		int dimensions = 144;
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
		double[] result = new double[144];
		Arrays.fill(result, 0);
		if (sequence_info != null) {
			HashMap<int[][], Integer> trans_map = sequence_info.sonority_transition_histogram_chromatic_simple;

			for (Map.Entry<int[][], Integer> transition : trans_map.entrySet()) {
				int[] ints_before = Arrays.copyOfRange(transition.getKey()[0], 1, 5);
				int[] ints_after = Arrays.copyOfRange(transition.getKey()[1], 1, 5);

				// Get number of notes in both sonorities of transition
				int size_before = (int) Arrays.stream(transition.getKey()[0]).filter(num -> num != -1).count();
				int size_after = (int) Arrays.stream(transition.getKey()[1]).filter(num -> num != -1).count();

				// Only count sonorities that contain at least 2 notes.
				if(size_before < 1 || size_after < 1) continue;

				for (int int_before: ints_before) {
					if (int_before == -1) break;
					for (int int_after: ints_after) {
						if (int_after == -1) break;
						result[12 * (int_before - 1) + int_after - 1] += transition.getValue();
					}
				}
			}

			result = MathAndStatsMethods.normalize(result);
		}
		return result;
	}
}
