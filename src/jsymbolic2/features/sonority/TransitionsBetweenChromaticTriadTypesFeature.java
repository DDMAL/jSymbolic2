package jsymbolic2.features.sonority;

import javax.sound.midi.*;
import ace.datatypes.FeatureDefinition;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import jsymbolic2.featureutils.MIDIFeatureExtractor;
import jsymbolic2.featureutils.VerticalSonorityContainer.triad_type;

import static jsymbolic2.featureutils.VerticalSonorityContainer.getTriadType;

import jsymbolic2.processing.MIDIIntermediateRepresentations;
import mckay.utilities.staticlibraries.MathAndStatsMethods;

/**
 * Contains the percentage of diatonic sonority transitions that portray
 * specific changes between triad types. Returns an array with 25 elements.
 * Distinguishes between minor triads and major triads. Also categorizes
 * non-triads into those that have too few or too many different pitches to be
 * triads, as well as those with a correct number of pitches, but that are
 * considered dissonant, i.e. they don't contain the correct intervals to be a
 * major or minor triad. The first five elements therefore contain the
 * percentage of sonority changes that go from a minor triad to another minor
 * triad, a major triad, a non-triad due to dissonance, a non-triad due to not
 * having enough different pitches and a non-triad due to having too many
 * different pitches in that order. The next five (els. 5, 6, 7, 8 and 9)
 * contain the percentage of those that transition from a major triad to the
 * same order of sonorities and so on. Schematically:
 * 
 * 						[min   -> min   , min   -> maj   , min   -> diss  , min   -> small, min   -> large]
 * 						[maj   -> min   , maj   -> maj   , maj   -> diss  , maj   -> small, maj   -> large]
 * Triad type change = 	[diss  -> min   , diss  -> maj   , diss  -> diss  , diss  -> small, diss  -> large]
 * 						[small -> min   , small -> maj   , small -> diss  , small -> small, small -> large]
 * 						[large -> min   , large -> maj   , large -> diss  , large -> small, large -> large]
 * 
 * Where min stands for minor triad, maj for major triad, diss for non-triad due
 * to dissonance, small for non-triad due to not having enough different pitches
 * and large for non-triad due to having too many different pitches
 * 
 * @author Jasper Teunen
 */
public class TransitionsBetweenChromaticTriadTypesFeature
		extends MIDIFeatureExtractor {
	/*
	 * CONSTRUCTOR
	 ******************************************************************************************/

	/**
	 * Basic constructor that sets the values of the fields inherited from this
	 * class' superclass.
	 */
	public TransitionsBetweenChromaticTriadTypesFeature() {
		String name = "Transitions Between Triad Types (Chromatic)";
		String code = "Son-91";
		String description = "Contains the percentage of chromatic sonority transitions that portray specific changes between triad types.";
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
				int[] son_before = transition.getKey()[0];
				int[] son_after = transition.getKey()[1];
				int size_before = (int) Arrays.stream(son_before).filter(num -> num != -1).count();
				int size_after = (int) Arrays.stream(son_after).filter(num -> num != -1).count();

				int type_before;
				int type_after;

				// minimum size of triad is 3 by definition
				// maximum size of triad is 4: root, third, fifth, octave as this feature uses
				// simple intervals
				if (size_before < 3)
					type_before = 3;
				else if (size_before > 4)
					type_before = 4;
				else {
					triad_type cons_triad_type = getTriadType(Arrays.copyOfRange(son_before, 1, 5), true);
					if (cons_triad_type == triad_type.minor)
						type_before = 0;
					else if (cons_triad_type == triad_type.major)
						type_before = 1;
					else {
						// get true size by subtracting 1 if octave is present
						int true_size = size_before - (int) Arrays.stream(son_before).filter(num -> num == 12).count();
						switch (true_size) {
							case 2:
								type_before = 3;
								break;
							case 3:
								type_before = 2;
								break;
							case 4:
								type_before = 4;
								break;
							default:
								type_before = -1;
								break;
						}
					}
				}

				// minimum size of triad is 3 by definition
				// maximum size of triad is 4: root, third, fifth, octave as this feature uses
				// simple intervals
				if (size_after < 3)
					type_after = 3;
				else if (size_after > 4)
					type_after = 4;
				else {
					triad_type cons_triad_type = getTriadType(Arrays.copyOfRange(son_after, 1, 5), true);
					if (cons_triad_type == triad_type.minor)
						type_after = 0;
					else if (cons_triad_type == triad_type.major)
						type_after = 1;
					else {
						// get true size by subtracting 1 if octave is present
						int true_size = size_after - (int) Arrays.stream(son_after).filter(num -> num == 12).count();
						switch (true_size) {
							case 2:
								type_after = 3;
								break;
							case 3:
								type_after = 2;
								break;
							case 4:
								type_after = 4;
								break;
							default:
								type_after = -1;
								break;
						}
					}
				}

				if (type_before > -1 && type_after > -1)
					result[5 * type_before + type_after] += transition.getValue();
			}

			result = MathAndStatsMethods.normalize(result);

			// for debugging
			// System.out.println("Transitions between chromatic triad types:");
			// for (int i = 0; i < result.length; i += 5)
			// 	System.out.println(Arrays.stream(result, i, i + 5)
			// 		.mapToObj(v -> "%.4f".formatted(v))
			// 		.collect(Collectors.joining(" ")));
		}
		return result;
	}
}
