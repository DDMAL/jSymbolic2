package jsymbolic2.features.sonority;

import javax.sound.midi.*;
import ace.datatypes.FeatureDefinition;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import jsymbolic2.featureutils.MIDIFeatureExtractor;
import static jsymbolic2.featureutils.VerticalSonorityContainer.isTriad;

import jsymbolic2.processing.MIDIIntermediateRepresentations;
import mckay.utilities.staticlibraries.MathAndStatsMethods;

/**
 * Contains the percentage of chromatic sonority transitions that portray
 * transitions to and from chromatic triads. Returns an array with four
 * elements. The first value contains the percentage of sonority changes that go
 * from triad to triad. The second value contains the percentage of those that
 * go from triad to non-triad. The third goes drom non-triad to triad and the
 * fourth from non-triad to non-triad. Schematically:
 * 
 * 								[triad     -> triad, triad     -> non-triad]
 * Transitions between triads = [non-triad -> triad, non-triad -> non-triad]
 * 
 * @author Jasper Teunen
 */
public class TransitionsBetweenChromaticTriadsFeature
		extends MIDIFeatureExtractor {
	/*
	 * CONSTRUCTOR
	 ******************************************************************************************/

	/**
	 * Basic constructor that sets the values of the fields inherited from this
	 * class' superclass.
	 */
	public TransitionsBetweenChromaticTriadsFeature() {
		String name = "Transitions Between Triads (Chromatic)";
		String code = "Son-88";
		String description = "Contains the percentage of chromatic sonority transitions that portray transitions to and from chromatic triads.";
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

				boolean is_triad_before = false;
				boolean is_triad_after = false;

				// minimum size of triad is 3 by definition
				// maximum size of triad is 4: root, third, fifth, octave as this feature uses simple intervals
				if (size_before > 2 && size_before < 5)
					if (isTriad(Arrays.copyOfRange(transition.getKey()[0], 1, 5), true))
						is_triad_before = true;

				if (size_after > 2 && size_after < 5)
					if (isTriad(Arrays.copyOfRange(transition.getKey()[1], 1, 5), true))
						is_triad_after = true;

				if (is_triad_before && is_triad_after)
					result[0] += transition.getValue();
				else if (is_triad_before && !is_triad_after)
					result[1] += transition.getValue();
				else if (!is_triad_before && is_triad_after)
					result[2] += transition.getValue();
				else if (!is_triad_before && !is_triad_after)
					result[3] += transition.getValue();
			}

			result = MathAndStatsMethods.normalize(result);
		}
		return result;
	}
}
