package jsymbolic2.features.sonority;

import javax.sound.midi.*;
import ace.datatypes.FeatureDefinition;
import java.util.Arrays;

import jsymbolic2.featureutils.MIDIFeatureExtractor;
import static jsymbolic2.featureutils.VerticalSonorityContainer.containsAllOf;
import static jsymbolic2.featureutils.VerticalSonorityContainer.containsOnly;
import jsymbolic2.processing.MIDIIntermediateRepresentations;

/**
 * Proportion of simple diatonic sonorities whose intervals consist of a third, a fourth, a sixth and
 * (optionally) an octave. Returns an array with only one element, as diatonic intervals don't distinguish
 * between minor/major variants. Second inversion tetrads are defined as vertical sonorities that must contain
 * diatonic intervals 3, 4 and 6 and that may contain diatonic interval 8 as well, but no others. Prevalence
 * of sonorities is calculated in relation to the piece duration. Values returned by this function should
 * therefore be interpreted as percentages of the total duration of the piece for which the sonority represents
 * a tetrad in the desired inversion. Note that sonorities consisting of 0 pitches (i.e. where all voices are
 * resting) are not considered, not for this feature, nor for the total duration of the piece.
 *
 * @author Jasper Teunen
 */
public class TetradSecondInversionDiatonicFeature
		extends MIDIFeatureExtractor
{
	/* CONSTRUCTOR ******************************************************************************************/

	
	/**
	 * Basic constructor that sets the values of the fields inherited from this class' superclass.
	 */
	public TetradSecondInversionDiatonicFeature()
	{
		String name = "Prevalence of Second Inversion Tetrads (Diatonic)";
		String code = "Son-38";
		String description = "Proportion of simple diatonic sonorities whose intervals consist of a third, a fourth, a sixth and (optionally) an octave.";
		boolean is_sequential = true;
		int dimensions = 1;
		definition = new FeatureDefinition(name, code, description, is_sequential, dimensions, jsymbolic2.Main.SOFTWARE_NAME_AND_VERSION);
		dependencies = null;
		offsets = null;
		is_default = true;
		is_secure = true;
	}
	

	/* PUBLIC METHODS ***************************************************************************************/
	
	
	/**
	 * Extract this feature from the given sequence of MIDI data and its associated information.
	 *
	 * @param sequence				The MIDI data to extract the feature from.
	 * @param sequence_info			Additional data already extracted from the the MIDI sequence.
	 * @param other_feature_values	The values of other features that may be needed to calculate this feature. 
	 *								The order and offsets of these features must be the same as those returned
	 *								by this class' getDependencies and getDependencyOffsets methods, 
	 *								respectively. The first indice indicates the feature/window, and the 
	 *								second indicates the value.
	 * @return						The extracted feature value(s).
	 * @throws Exception			Throws an informative exception if the feature cannot be calculated.
	 */
	@Override
	public double[] extractFeature( Sequence sequence,
									MIDIIntermediateRepresentations sequence_info,
									double[][] other_feature_values )
	throws Exception
	{
		double[] result = new double[1];
		Arrays.fill(result, 0.0);
		if (sequence_info != null)
		{   
            // Only looks at simple intervals, this will get accurate results for large sonorities
            int[][] unique_sonorities = sequence_info.unique_vertical_sonorities_diatonic_simple;
            double[] sonority_prevalence = sequence_info.vertical_sonority_histogram_diatonic_simple;

            // Find desired consonances and add their prevalence
            for (int i = 0; i<unique_sonorities.length; i++){

                // Boolean that determines whether or not the current sonority is a Tetrad in second inversion.
				// Checks if it contains a fourth and a sixth. Octaves are allowed but not required.
				boolean count = containsAllOf(unique_sonorities[i], new int[] {3, 4, 6}) &&
			 		containsOnly(unique_sonorities[i], new int[] {3, 4, 6, 8});

                if (count) {
                    result[0] += sonority_prevalence[i];
                }
            }
        }
		return result;
	}
}
