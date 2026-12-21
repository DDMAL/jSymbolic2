package jsymbolic2.features.sonority;

import javax.sound.midi.*;
import ace.datatypes.FeatureDefinition;
import java.util.Arrays;
import java.util.stream.IntStream;

import jsymbolic2.featureutils.MIDIFeatureExtractor;
import static jsymbolic2.featureutils.VerticalSonorityContainer.containsAllOf;
import static jsymbolic2.featureutils.VerticalSonorityContainer.containsOnly;
import jsymbolic2.processing.MIDIIntermediateRepresentations;

/**
 * to do
 *
 * @author Jasper Teunen
 */
public class TetradInversionsByLowestNoteChromaticFeature
		extends MIDIFeatureExtractor
{
	/* CONSTRUCTOR ******************************************************************************************/

	
	/**
	 * Basic constructor that sets the values of the fields inherited from this class' superclass.
	 */
	public TetradInversionsByLowestNoteChromaticFeature()
	{
		String name = "Prevalence of Chromatic Tetrad Inversions by Lowest Note Pitch Class";
		String code = "Son-62";
		String description = "to do";
		boolean is_sequential = true;
		int dimensions = 420;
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
		double[] result = new double[420];
		Arrays.fill(result, 0.0);
		if (sequence_info != null)
		{   
            // Get data for chromatic simple sonorities
            int[][][] sons = sequence_info.unique_vertical_sonorities_by_lowest_note_chromatic_simple;
            double[][] hists = sequence_info.vertical_sonority_histogram_by_lowest_note_chromatic_simple;

            // Define which intervals to search in which order
            int[][] inversion_key = {
                // === root position ===
                {4, 7, 10}, // Dominanth seventh
                {3, 7, 10}, // Minor seventh
                {3, 6, 10}, // Half-diminished seventh
                {4, 7, 11}, // Major seventh
                {3, 7, 11}, // Minor-major seventh
                {4, 8, 11}, // Augmented major seventh

                // === first inversion ===
                {3, 6, 8},  // Dominanth seventh
                {4, 7, 9},  // Minor seventh
                {3, 7, 9},  // Half-diminished seventh
                {3, 7, 8},  // Major seventh
                {4, 8, 9},  // Minor-major seventh
                {4, 7, 8},  // Augmented major seventh

                // === second inversion ===
                {3, 5, 9},  // Dominanth seventh
                {3, 5, 8},  // Minor seventh
                {4, 6, 9},  // Half-diminished seventh
                {4, 5, 9},  // Major seventh
                {4, 5, 8},  // Minor-major seventh
                {3, 4, 8},  // Augmented major seventh
                
                // === third inversion ===
                {2, 6, 9},  // Dominanth seventh
                {2, 5, 9},  // Minor seventh
                {2, 5, 8},  // Half-diminished seventh
                {1, 5, 8},  // Major seventh
                {1, 4, 8},  // Minor-major seventh
                {1, 5, 9}   // Augmented major seventh
            };

            // Iterate through lowest note pitch classes
            for (int lowest_note = 0; lowest_note < sons.length; lowest_note++){
                // Find desired consonances and add their prevalence
                for (int i = 0; i<sons[lowest_note].length; i++){
                    if ((int) Arrays.stream(sons[lowest_note][i]).filter(num -> num != -1).count() > 1) {
                        for (int j = 0; j<inversion_key.length; j++){
                            // Get all inversions
                            int[] required_intervals = inversion_key[j];
                            boolean count = containsAllOf(sons[lowest_note][i], required_intervals) &&
                                            containsOnly(sons[lowest_note][i],
                                                IntStream.concat(Arrays.stream(required_intervals),
                                                IntStream.of(12)).toArray());
                            if (count) {
                                result[lowest_note*35 + (j/6) * 7 + j % 6] += hists[lowest_note][i];
                            }
                        }
                    }
                }
                // Add for combined prevalences
                for (int j = 0; j < 11; j++) {
                    if (j < 4){
                        double sum_of_tetrads = 0;
                        for (int k = 0; k < 6; k++) {
                            sum_of_tetrads += result[lowest_note*35 + j*7 + k];
                        }
                        result[lowest_note*35 + 6 + j*7] = sum_of_tetrads;
                    } else {
                        double sum_of_tetrads = 0;
                        for (int k = 0; k < 4; k++) {
                            sum_of_tetrads += result[lowest_note*35 + k*7 + j-4];
                        }
                        result[lowest_note*35 + 24 + j] = sum_of_tetrads;
                    }
                }
            }
        }
        // for debugging:
        // System.out.println("by lowest: " + Arrays.toString(IntStream.range(0, 7).mapToDouble(j -> IntStream.range(0, 12).mapToDouble(i -> result[(i + 1) * 35 - 7 + j]).sum()).mapToObj(x -> String.format("%.7f", x)).toArray()));
		return result;
	}
}
