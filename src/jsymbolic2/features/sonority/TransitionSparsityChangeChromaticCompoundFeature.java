package jsymbolic2.features.sonority;

import javax.sound.midi.*;
import ace.datatypes.FeatureDefinition;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import jsymbolic2.featureutils.MIDIFeatureExtractor;
import jsymbolic2.processing.MIDIIntermediateRepresentations;
import mckay.utilities.staticlibraries.MathAndStatsMethods;

/**
 * Tracks the change in sparsity from one chromatic compound sonority to the
 * next. Returns an array with three elements. The first element portrays the
 * percentage of sonority transitions that feature a decrease in number of
 * notes/intervals, or, equivalently, an increase in sparsity. The second
 * element portrays the percentage of transitions for which sparsity stays
 * constant and the third element portrays the percentage of transitions where
 * an increase in number of notes/intervals, or, equivalently, a decrease in
 * sparsity is observed. It can be schematically represented as follows:
 * 
 * Transition sparsity change = [fewer notes, constant, more notes]
 * 
 * @author Jasper Teunen
 */
public class TransitionSparsityChangeChromaticCompoundFeature
		extends MIDIFeatureExtractor {
	/*
	 * CONSTRUCTOR
	 ******************************************************************************************/

	/**
	 * Basic constructor that sets the values of the fields inherited from this
	 * class' superclass.
	 */
	public TransitionSparsityChangeChromaticCompoundFeature() {
		String name = "Transition Sparsity Change (Chromatic Compound)";
		String code = "Son-68";
		String description = "Transition sparsity change = [fewer notes, constant, more notes]";
		boolean is_sequential = true;
		int dimensions = 3;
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
		double[] result = new double[3];
		Arrays.fill(result, 0);
		if (sequence_info != null) {
			HashMap<int[][], Integer> trans_map = sequence_info.sonority_transition_histogram_chromatic_compound;

			for (Map.Entry<int[][], Integer> transition: trans_map.entrySet()) {

				// Get number of notes in both sonorities of transition
				int size_before = (int) Arrays.stream(transition.getKey()[0]).filter(num -> num != -1).count();
				int size_after = (int) Arrays.stream(transition.getKey()[1]).filter(num -> num != -1).count();

				if (size_before > size_after) result[0] += transition.getValue();
				else if (size_before == size_after) result[1] += transition.getValue();
				else if (size_before < size_after) result[2] += transition.getValue();

			}

			result = MathAndStatsMethods.normalize(result);
		}
		return result;
	}
}
