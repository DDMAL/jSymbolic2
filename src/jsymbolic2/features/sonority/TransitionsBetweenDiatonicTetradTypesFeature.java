package jsymbolic2.features.sonority;

import javax.sound.midi.*;
import ace.datatypes.FeatureDefinition;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import jsymbolic2.featureutils.MIDIFeatureExtractor;

import static jsymbolic2.featureutils.VerticalSonorityContainer.isTetrad;

import jsymbolic2.processing.MIDIIntermediateRepresentations;
import mckay.utilities.staticlibraries.MathAndStatsMethods;

/**
 * 
 * @author Jasper Teunen
 */
public class TransitionsBetweenDiatonicTetradTypesFeature
		extends MIDIFeatureExtractor {
	/*
	 * CONSTRUCTOR
	 ******************************************************************************************/

	/**
	 * Basic constructor that sets the values of the fields inherited from this
	 * class' superclass.
	 */
	public TransitionsBetweenDiatonicTetradTypesFeature() {
		String name = "Transitions Between Tetrad Types (Diatonic)";
		String code = "Son-98";
		String description = "";
		boolean is_sequential = true;
		int dimensions = 16;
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
		double[] result = new double[16];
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

				// minimum size of tetrad is 4 by definition
				// maximum size of tetrad is 5: root, third, fifth, seventh, octave as
				// this feature uses simple intervals
				if (size_before < 4)
					type_before = 2;
				else if (size_before > 5)
					type_before = 3;
				else {
					if (isTetrad(Arrays.copyOfRange(son_before, 1, 5), false))
						type_before = 0;
					else {
						// get true size by subtracting 1 if octave is present
						int true_size = size_before - (int) Arrays.stream(son_before).filter(num -> num == 8).count();
						switch(true_size){
							case 3: type_before = 2; break;
							case 4: type_before = 1; break;
							case 5: type_before = 3; break;
							default: type_before = -1; break;
						}
					}
				}

				// minimum size of tetrad is 4 by definition
				// maximum size of tetrad is 5: root, third, fifth, seventh, octave as
				// this feature uses simple intervals
				if (size_after < 4)
					type_after = 2;
				else if (size_after > 5)
					type_after = 3;
				else {
					if (isTetrad(Arrays.copyOfRange(son_after, 1, 5), false))
						type_after = 0;
					else {
						// get true size by subtracting 1 if octave is present
						int true_size = size_after - (int) Arrays.stream(son_after).filter(num -> num == 8).count();
						switch(true_size){
							case 3: type_after = 2; break;
							case 4: type_after = 1; break;
							case 5: type_after = 3; break;
							default: type_after = -1; break;
						}
					}
				}

				if (type_before > -1 && type_after > -1)
					result[4*type_before + type_after] += transition.getValue();
			}

			result = MathAndStatsMethods.normalize(result);
		}
		return result;
	}
}
