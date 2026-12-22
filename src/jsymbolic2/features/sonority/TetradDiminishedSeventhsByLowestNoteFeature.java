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
 * The prevalence of diminished sevenths separated by lowest note pitch class.
 * Returns 12 values. Diminished seventh tetrads are treated separately because
 * their inversions are not enharmonically distinct.
 *
 * @author Jasper Teunen
 */
public class TetradDiminishedSeventhsByLowestNoteFeature
		extends MIDIFeatureExtractor
{
	/* CONSTRUCTOR ******************************************************************************************/

	
	/**
	 * Basic constructor that sets the values of the fields inherited from this class' superclass.
	 */
	public TetradDiminishedSeventhsByLowestNoteFeature()
	{
		String name = "Prevalence of Diminished Seventh Tetrads by Lowest Note Pitch Class";
		String code = "Son-63";
		String description = "The prevalence of diminished sevenths separated by lowest note pitch class.";
		boolean is_sequential = true;
		int dimensions = 12;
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
		double[] result = new double[12];
		Arrays.fill(result, 0.0);
		if (sequence_info != null)
		{   
            // Get data for chromatic simple sonorities
            int[][][] sons = sequence_info.unique_vertical_sonorities_by_lowest_note_chromatic_simple;
            double[][] hists = sequence_info.vertical_sonority_histogram_by_lowest_note_chromatic_simple;

            // Diminshed Seventh Intervals
            int[] required_intervals = new int[] {3, 6, 9};

            // Iterate through lowest note pitch classes
            for (int lowest_note = 0; lowest_note < sons.length; lowest_note++){
                // Find desired consonances and add their prevalence
                for (int i = 0; i<sons[lowest_note].length; i++){
                    if ((int) Arrays.stream(sons[lowest_note][i]).filter(num -> num != -1).count() > 1) {
                        boolean count = containsAllOf(sons[lowest_note][i], required_intervals) &&
                                        containsOnly(sons[lowest_note][i],
                                            IntStream.concat(Arrays.stream(required_intervals),
                                            IntStream.of(12)).toArray());
                        if (count) {
                            result[lowest_note] += hists[lowest_note][i];
                        }
                    }
                }
            }
        }
		return result;
	}
}
