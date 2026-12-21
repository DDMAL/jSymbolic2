package jsymbolic2.featureutils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;

import mckay.utilities.staticlibraries.MathAndStatsMethods;

/**
 * This class bundles all functionality related to vertical sonority. Objects of this class consist of the vertical
 * sonority sounding at every note slice, represented in several different ways.
 * 
 * @author Jasper Teunen
 */
public class VerticalSonorityContainer {

    /* PUBLIC FIELDS ****************************************************************************************/

	
	/**
	 * The total number of unique sonorities consisting of compound chromatic intervals. 
	 */
    public final int NUMBER_OF_COMPOUND_CHROMATIC_SONORITIES;

    /**
	 * The total number of unique sonorities consisting of simple chromatic intervals. 
	 */
	public final int NUMBER_OF_SIMPLE_CHROMATIC_SONORITIES;

    /**
	 * The total number of unique sonorities consisting of compound diatonic intervals. 
	 */
	public final int NUMBER_OF_COMPOUND_DIATONIC_SONORITIES;

    /**
	 * The total number of unique sonorities consisting of simple diatonic intervals. 
	 */
	public final int NUMBER_OF_SIMPLE_DIATONIC_SONORITIES;

    public enum triad_type {
            minor,
            major,
            none
        }

    public enum triad_inversion {
            root,
            first,
            second,
            no_triad
        }

    
    public record TriadData(triad_type type, triad_inversion inversion) {}

    public enum tetrad_type {
            dominant_seventh,
            minor_seventh,
            half_diminished_seventh,
            major_seventh,
            minor_major_seventh,
            augmented_major_seventh,
            diminished_seventh,
            none
        }

    public enum tetrad_inversion {
            root,
            first,
            second,
            third,
            diminished_seventh, // inversions of diminished sevenths are not enharmonically distinct
            no_tetrad
        }

    
    public record TetradData(tetrad_type type, tetrad_inversion inversion) {}
	
	/* PRIVATE FIELDS ***************************************************************************************/

	private int[][] basic_sonority_by_slice;

	private int[][] sonorities_chromatic_compound;

	private int[][] sonorities_chromatic_simple;

	private int[][] sonorities_diatonic_compound;

	private int[][] sonorities_diatonic_simple;

	private int[][] unique_sonorities_chromatic_compound;

	private int[][] unique_sonorities_chromatic_simple;

	private int[][] unique_sonorities_diatonic_compound;

	private int[][] unique_sonorities_diatonic_simple;

	private double[] sonority_histogram_chromatic_compound;

	private double[] sonority_histogram_chromatic_simple;

	private double[] sonority_histogram_diatonic_compound;

	private double[] sonority_histogram_diatonic_simple;

    private int[][][] unique_sonorities_by_lowest_note_chromatic_compound;

    private int[][][] unique_sonorities_by_lowest_note_chromatic_simple;

    private int[][][] unique_sonorities_by_lowest_note_diatonic_compound;

    private int[][][] unique_sonorities_by_lowest_note_diatonic_simple;

	private double[][] sonority_histogram_by_lowest_note_chromatic_compound;

	private double[][] sonority_histogram_by_lowest_note_chromatic_simple;

	private double[][] sonority_histogram_by_lowest_note_diatonic_compound;

	private double[][] sonority_histogram_by_lowest_note_diatonic_simple;

	private HashMap<int[][], Integer> transition_histogram_chromatic_compound;

	private HashMap<int[][], Integer> transition_histogram_chromatic_simple;

	private HashMap<int[][], Integer> transition_histogram_diatonic_compound;

	private HashMap<int[][], Integer> transition_histogram_diatonic_simple;

    private LinkedList<Double> sonority_durations;

    private int n_vson;

    private boolean count_tritones_as_fifths;


    /* CONSTRUCTOR ******************************************************************************************/
	
	
	/**
	 * Parse the note slices into the vertical sonority information contained within this object.
	 */
	public VerticalSonorityContainer(
        NoteSliceContainer slice_container,
        int n_vson,
        boolean count_tritones_as_fifths)
	{
        sonority_durations = slice_container.getSmallestRhythmicValueByNoteSlice();
        this.n_vson = n_vson;
        this.count_tritones_as_fifths = count_tritones_as_fifths;

		// Initialize intermediate representations of sonority by note slice to correct size
		basic_sonority_by_slice = new int[slice_container.TOTAL_NUMBER_OF_SLICES][];
		sonorities_chromatic_compound = new int[slice_container.TOTAL_NUMBER_OF_SLICES][n_vson];
		sonorities_chromatic_simple = new int[slice_container.TOTAL_NUMBER_OF_SLICES][n_vson];
		sonorities_diatonic_compound = new int[slice_container.TOTAL_NUMBER_OF_SLICES][n_vson];
		sonorities_diatonic_simple = new int[slice_container.TOTAL_NUMBER_OF_SLICES][n_vson];

        // Initialize hashmap that translated chormatic intervals to diatonic intervals
        HashMap<Integer, Integer> diatonic_translator = this.createDiatonicHashmap();

        // Initialize note_slices
        LinkedList<LinkedList<Integer>> note_slices = slice_container.getAllNoteSlices();

		// Iterate through note slices
		for (int slice = 0; slice < slice_container.TOTAL_NUMBER_OF_SLICES; slice++){
			// Get slice, slices are already sorted low to high
			LinkedList<Integer> current_slice = note_slices.get(slice);
			
			// Initialize current vertical sonority and vertical sonority without duplicate intervals
			int[] current_chromatic = new int[current_slice.size()];
			Arrays.fill(current_chromatic, -1);
			ArrayList<Integer> current_chromatic_no_dupes = new ArrayList<>();


			// Translate to diatonic
			int[] current_diatonic = new int[n_vson];
			Arrays.fill(current_diatonic, -1);

            if (current_slice.size() != 0){
                // Set first element of vertical sonority to lowest pitch
                current_chromatic[0] = current_slice.get(0);
                current_chromatic_no_dupes.add(current_slice.get(0));
			    current_diatonic[0] = current_chromatic_no_dupes.get(0);
            }

			// Set other elements to chromatic intervals
			if (current_slice.size() > 1){
				for (int i = 1; i < current_slice.size(); i++){
					int interval_chromatic = current_slice.get(i) - current_slice.get(0);
					current_chromatic[i] = interval_chromatic;
					if(interval_chromatic != 0 && interval_chromatic != current_chromatic[i-1]){
						current_chromatic_no_dupes.add(interval_chromatic);
					}
				}
			}


			// Add to vertical sonority list
			basic_sonority_by_slice[slice] = current_chromatic;

			for (int j=0; j < n_vson; j++){
				if (j < current_chromatic_no_dupes.size()){
					sonorities_chromatic_compound[slice][j] = current_chromatic_no_dupes.get(j);
				} else {
					sonorities_chromatic_compound[slice][j] = -1;
				}
			}

			for (int j=1; j < Math.min(n_vson -1, current_chromatic_no_dupes.size()); j++){
				current_diatonic[j] = diatonic_translator.get(current_chromatic_no_dupes.get(j));
			}

            // Transform compound intervals into simple intervals, removing duplicates
            int[] current_chromatic_simple = this.getUniqueSimpleIntervals(current_chromatic, true);
            int[] current_diatonic_simple = this.getUniqueSimpleIntervals(current_diatonic, false);

			// Put sonorities in relevant arrays
			sonorities_chromatic_simple[slice] = current_chromatic_simple;
			sonorities_diatonic_simple[slice] = current_diatonic_simple;
			sonorities_diatonic_compound[slice] = current_diatonic;

		}

		unique_sonorities_chromatic_compound = this.getUniqueSonorities(sonorities_chromatic_compound);
        unique_sonorities_chromatic_simple = this.getUniqueSonorities(sonorities_chromatic_simple);
        unique_sonorities_diatonic_compound = this.getUniqueSonorities(sonorities_diatonic_compound);
        unique_sonorities_diatonic_simple = this.getUniqueSonorities(sonorities_diatonic_simple);

		NUMBER_OF_COMPOUND_CHROMATIC_SONORITIES = unique_sonorities_chromatic_compound.length;
		NUMBER_OF_SIMPLE_CHROMATIC_SONORITIES = unique_sonorities_chromatic_simple.length;
		NUMBER_OF_COMPOUND_DIATONIC_SONORITIES = unique_sonorities_diatonic_compound.length;
		NUMBER_OF_SIMPLE_DIATONIC_SONORITIES = unique_sonorities_diatonic_simple.length;

        // Initialize histograms
		sonority_histogram_chromatic_compound = this.initializeHistogram(
            sonorities_chromatic_compound,
            unique_sonorities_chromatic_compound,
            NUMBER_OF_COMPOUND_CHROMATIC_SONORITIES);

		sonority_histogram_chromatic_simple = this.initializeHistogram(
            sonorities_chromatic_simple,
            unique_sonorities_chromatic_simple,
            NUMBER_OF_SIMPLE_CHROMATIC_SONORITIES);

		sonority_histogram_diatonic_compound = this.initializeHistogram(
            sonorities_diatonic_compound,
            unique_sonorities_diatonic_compound,
            NUMBER_OF_COMPOUND_DIATONIC_SONORITIES);

		sonority_histogram_diatonic_simple = this.initializeHistogram(
            sonorities_diatonic_simple,
            unique_sonorities_diatonic_simple,
            NUMBER_OF_SIMPLE_DIATONIC_SONORITIES);
        
        // Get array with unique sonorities for each lowest note pitch class
        unique_sonorities_by_lowest_note_chromatic_compound = this.initializeSonoritiesByLowestNote(sonorities_chromatic_compound);
        unique_sonorities_by_lowest_note_chromatic_simple = this.initializeSonoritiesByLowestNote(sonorities_chromatic_simple);
        unique_sonorities_by_lowest_note_diatonic_compound = this.initializeSonoritiesByLowestNote(sonorities_diatonic_compound);
        unique_sonorities_by_lowest_note_diatonic_simple = this.initializeSonoritiesByLowestNote(sonorities_diatonic_simple);

        // Get their histograms
        sonority_histogram_by_lowest_note_chromatic_compound = this.initializeHistogramByLowestNote(
            sonorities_chromatic_compound,
            unique_sonorities_by_lowest_note_chromatic_compound);
        sonority_histogram_by_lowest_note_chromatic_simple = this.initializeHistogramByLowestNote(
            sonorities_chromatic_simple,
            unique_sonorities_by_lowest_note_chromatic_simple);
        sonority_histogram_by_lowest_note_diatonic_compound = this.initializeHistogramByLowestNote(
            sonorities_diatonic_compound,
            unique_sonorities_by_lowest_note_diatonic_compound);
        sonority_histogram_by_lowest_note_diatonic_simple = this.initializeHistogramByLowestNote(
            sonorities_diatonic_simple,
            unique_sonorities_by_lowest_note_diatonic_simple);


        // Make transition histograms
        transition_histogram_chromatic_compound = this.intializeTransitionHistogram(sonorities_chromatic_compound);
        transition_histogram_chromatic_simple = this.intializeTransitionHistogram(sonorities_chromatic_simple);
        transition_histogram_diatonic_compound = this.intializeTransitionHistogram(sonorities_diatonic_compound);
        transition_histogram_diatonic_simple = this.intializeTransitionHistogram(sonorities_diatonic_simple);
	}

	/* PUBLIC METHODS **************************************************************************************/
	
    public int[][] getChromaticCompoundSonorities(){
        return this.sonorities_chromatic_compound;
    }

	public int[][] getChromaticSimpleSonorities(){
        return this.sonorities_chromatic_simple;
    }

	public int[][] getDiatonicCompoundSonorities(){
        return this.sonorities_diatonic_compound;
    }

	public int[][] getDiatonicSimpleSonorities(){
        return this.sonorities_diatonic_simple;
    }

    public int[][] getUniqueChromaticCompoundSonorities(){
        return this.unique_sonorities_chromatic_compound;
    }

	public int[][] getUniqueChromaticSimpleSonorities(){
        return this.unique_sonorities_chromatic_simple;
    }

	public int[][] getUniqueDiatonicCompoundSonorities(){
        return this.unique_sonorities_diatonic_compound;
    }

	public int[][] getUniqueDiatonicSimpleSonorities(){
        return this.unique_sonorities_diatonic_simple;
    }

	public double[] getChromaticCompoundSonorityHistogram(){
        return this.sonority_histogram_chromatic_compound;
    }

	public double[] getChromaticSimpleSonorityHistogram(){
        return this.sonority_histogram_chromatic_simple;
    }

	public double[] getDiatonicCompoundSonorityHistogram(){
        return this.sonority_histogram_diatonic_compound;
    }

	public double[] getDiatonicSimpleSonorityHistogram(){
        return this.sonority_histogram_diatonic_simple;
    }

    public int[][][] getUniqueChromaticCompoundSonoritiesByLowestNote(){
        return this.unique_sonorities_by_lowest_note_chromatic_compound;
    }

	public int[][][] getUniqueChromaticSimpleSonoritiesByLowestNote(){
        return this.unique_sonorities_by_lowest_note_chromatic_simple;
    }

	public int[][][] getUniqueDiatonicCompoundSonoritiesByLowestNote(){
        return this.unique_sonorities_by_lowest_note_diatonic_compound;
    }

	public int[][][] getUniqueDiatonicSimpleSonoritiesByLowestNote(){
        return this.unique_sonorities_by_lowest_note_diatonic_simple;
    }

	public double[][] getChromaticCompoundSonorityHistogramByLowestNote(){
        return this.sonority_histogram_by_lowest_note_chromatic_compound;
    }

	public double[][] getChromaticSimpleSonorityHistogramByLowestNote(){
        return this.sonority_histogram_by_lowest_note_chromatic_simple;
    }

	public double[][] getDiatonicCompoundSonorityHistogramByLowestNote(){
        return this.sonority_histogram_by_lowest_note_diatonic_compound;
    }

	public double[][] getDiatonicSimpleSonorityHistogramByLowestNote(){
        return this.sonority_histogram_by_lowest_note_diatonic_simple;
    }

	public HashMap<int[][], Integer> getChromaticCompoundTransitionHistogram(){
        return this.transition_histogram_chromatic_compound;
    }

	public HashMap<int[][], Integer> getChromaticSimpleTransitionHistogram(){
        return this.transition_histogram_chromatic_simple;
    }

	public HashMap<int[][], Integer> getDiatonicCompoundTransitionHistogram(){
        return this.transition_histogram_diatonic_compound;
    }

	public HashMap<int[][], Integer> getDiatonicSimpleTransitionHistogram(){
        return this.transition_histogram_diatonic_simple;
    }

	public int getUniqueChromaticCompoundTransitions(){
        return this.transition_histogram_chromatic_compound.size();
    }

	public int getUniqueChromaticSimpleTransitions(){
        return this.transition_histogram_chromatic_simple.size();
    }

	public int getUniqueDiatonicCompoundTransitions(){
        return this.transition_histogram_diatonic_compound.size();
    }

	public int getUniqueDiatonicSimpleTransitions(){
        return this.transition_histogram_diatonic_simple.size();
    }

    /**
     * Translation of chromatic to diatonic intervals. This process occurs enharmonically, meaning that no 
     * differentiation between enharmonic equivalents occurs. 
     * 
     * Unisons are labelled 1, seconds 2, thirds 3 and so on.
     * 
     * The class variable count_tritones_as_fifths decides wether or not tritones are counted as fifths or fourths
     * 
     * @return A hashmap that can be used to translate chromatic intervals to diatonic intervals by calling
     * hashmap.get(chromatic_interval)
     */
    private HashMap<Integer, Integer> createDiatonicHashmap(){
		// Translation for simple intervals (smaller than octave)
		HashMap<Integer, Integer> diatonic_translation_simple = new HashMap<Integer, Integer>();
		diatonic_translation_simple.put(0, 1); // enharmonic unison to diatonic unison
		diatonic_translation_simple.put(1, 2); // enharmonic minor second to diatonic second
		diatonic_translation_simple.put(2, 2); // enharmonic major second to diatonic second
		diatonic_translation_simple.put(3, 3); // enharmonic minor third to diatonic third
		diatonic_translation_simple.put(4, 3); // enharmonic major third to diatonic third
		diatonic_translation_simple.put(5, 4); // enharmonic perfect fourth to diatonic fourth

        // Tritone counted as fifth or fourth, depending on parameter "countTritonesAsFifths"
		if (count_tritones_as_fifths) diatonic_translation_simple.put(6, 5); // tritone counted as diatonic fifth
        else diatonic_translation_simple.put(6,4); // tritone counted as diatonic fourth

		diatonic_translation_simple.put(7, 5); // enharmonic perfect fifth to diatonic fifth
		diatonic_translation_simple.put(8, 6); // enharmonic minor sixth to diatonic sixth
		diatonic_translation_simple.put(9, 6); // enharmonic major sixth to diatonic sixth
		diatonic_translation_simple.put(10, 7); // enharmonic minor seventh to diatonic seventh
		diatonic_translation_simple.put(11, 7); // enharmonic major seventh to diatonic seventh

		// Exanding to compound intervals
		HashMap<Integer, Integer> diatonic_translation_compound = new HashMap<Integer, Integer>();
		for (int i=0; i < 128; i++){
            // Translate the simple interval to its diatonic equivalent
            int simple_interval = diatonic_translation_simple.get(i%12);

            // Place the simple interval in its correct octave to obtain the compound interval
			diatonic_translation_compound.put(i, simple_interval + (i/12) * 7);
		}
        return diatonic_translation_compound;
    }

    /**
     * Returns all unique intervals in the given sonority. Unisons are never returned and octaves are given as 12
     * for chromatic sonorities or 8 for diatonic sonorities instead of 0 and 1 respectively to clearly indicated
     * that they are (compound) octaves and not unisons
     * 
     * @param compound_sonority     The original sonority to be translated
     * @param is_chromatic          Whether or not this sonority is chromatic or diatonic
     * @return                      An array with only the unique intervals
     */
    private int[] getUniqueSimpleIntervals(int[] compound_sonority, boolean is_chromatic){
        // Get unique simple intervals
        TreeSet<Integer> simple_interval_set = new TreeSet<>();
        for (int j=1; j<compound_sonority.length; j++){
            // Map to octave range
            if (is_chromatic && compound_sonority[j] != 0 && compound_sonority[j] != -1){
                /**
                 * Chromatic intervals range from 1 - 12. 0 is not included, because it implies a doubling of the
                 * lowest note and this function is only concerned with unique pitches. Octaves are represented as
                 * 12 and not as 0 to clearly differentiate them from unisons
                 */ 
                simple_interval_set.add(Math.floorMod(compound_sonority[j]-1, 12)+1);
            } else if (!is_chromatic && compound_sonority[j] != 1 && compound_sonority[j] != -1){
                /**
                 * For similar reasons, diatonic intervals range from 2 - 8. 1, the unison, is again not included
                 * and octaves, 8, are represented as such to differentiate them from unisons.
                 */
                simple_interval_set.add(Math.floorMod(compound_sonority[j]-2, 7)+2);
            }
        }
        // Initialize the actual sonority array
        int[] simple_sonority = new int[n_vson];
		Arrays.fill(simple_sonority, -1);

        // Set first element to lowest note
        if (compound_sonority.length != 0)
            simple_sonority[0] = compound_sonority[0];

        // Fill the rest of the array, upto size n_vson, with simple intervals
        int j = 1;
        for (int value : simple_interval_set){
            if (j >= n_vson) break;
            simple_sonority[j++] = value;
        }

        return simple_sonority;
    }

    // Get all unique chromatic sonorities and put them in unique_vertical_sonorities_chromatic
		// Bass notes are removed as they don't define sonority
    /**
     * Get all unique sonorities. These are reduced representations that don't include the lowest note, as a
     * differing lowest note does not a unique sonority make. This enables easy grouping of sonorities with
     * identical intervals. The sonorities are automatically sorted with "sortUniqueSonorities"
     * 
     * @param sonorities    All sonorities
     * @return              A sorted array of all unique values of "sonorities"
     */
    private int[][] getUniqueSonorities(int[][] sonorities){
        Set<String> seen = new HashSet<>();
        // Return sorted version of unique sonority array
		return this.sortUniqueSonorities(Arrays.stream(sonorities)
			.map(arr -> Arrays.copyOfRange(arr, 1, arr.length)) // removes lowest note
			.filter(arr -> seen.add(Arrays.toString(arr))) // removes duplicates
			.toArray(int[][]::new));	// converts back to array
    }

    /**
     * Counts the amount of elements of a sonority that represent notes, i.e. all elements that are not -1.
     * 
     * @param son   The sonority whose notes will be counted
     * @return      The number of notes in son
     */
	private static int countNotesInSonority(int[] son) {
		for (int i=0; i<son.length; i++){
			if (son[i] == -1){
				return son.length - i - 1;
			}
		}
		return son.length;
	}

	/**
     * Compares sonorities so that they can be ordered in sonority arrays. Every element is checked one by one,
     * from left to right, with smaller intervals ordered before larger intervals.
     * 
     * @param son_1     first sonority
     * @param son_2     second sonority
     * @return          comparison between first value that differs between the sonorities
     */
	private static int compareSonorities(int[] son_1, int[] son_2) {
		for (int i = 0; i < son_1.length; i++) {
			int result = Integer.compare(son_1[i], son_2[i]);
			if (result != 0) {return result;}
		}
		return 0;
	}

    /**
     * Sorts the unique sonorities. They are first sorted by the amount of notes that they contain and then by
     * ascending interval size. If the first interval is the same size, the second interval is compared. If that
     * is also identical, the third interval is compared and so on.
     * 
     * @param unique_sonorities All unique vertical sonorities
     * @return                  Sorted array of the unique sonorities
     */
    private int[][] sortUniqueSonorities(int[][] unique_sonorities){
        Arrays.sort(unique_sonorities, Comparator
			.comparingInt(VerticalSonorityContainer::countNotesInSonority)
			.thenComparing(VerticalSonorityContainer::compareSonorities));
        return unique_sonorities;
    }

    /**
     * Create a histogram for the prevalence of each unique sonority. The histogram is weighted by the duration
     * of each sonority.
     * 
     * @param all_sonorities                All sonorities
     * @param unique_sonorities             All unique interval combinations in all_sonorities
     * @param NUMBER_OF_UNIQUE_SONORITIES   The number of unique interval combinations
     * @return                              A weighted histogram of the prevalence of the unique sonorities
     */
    private double[] initializeHistogram(
        int[][] all_sonorities,
        int[][] unique_sonorities,
        int NUMBER_OF_UNIQUE_SONORITIES) {
        
        double[] histogram = new double[NUMBER_OF_UNIQUE_SONORITIES];
        if (sonority_durations.isEmpty()) return histogram;
        // Go through all unique sonorities
        for (int i = 0; i < NUMBER_OF_UNIQUE_SONORITIES; i++){
            // Go through all sonorities
            for (int j= 0; j < all_sonorities.length; j++){
                // Check if the intervals in unique_sonorities match those from sonorities
                if (Arrays.equals(unique_sonorities[i],
                    Arrays.copyOfRange(all_sonorities[j], 1, n_vson))){
                    // Scale by duration
                    histogram[i] += sonority_durations.get(j);
                }
            }
        }
        return MathAndStatsMethods.normalize(histogram);
    }

    /**
     * Creates an arraylist with twelve elements where each element with index i contains a set that contains
     * all the unique vertical sonorities that have i as their lowest note pitch class
     * 
     * @param all_sons  All sonorities
     * @return          Arraylist with all unique sonorities sorted by their lowest note pitch class
     */
    private int[][][] initializeSonoritiesByLowestNote(
        int[][] all_sons
    ) {
        ArrayList<TreeSet<int[]>> unique_sons_by_lowest_pitch = new ArrayList<>();

        // Ensures that the set will compare the contents of the array to determine unique arrays
        Comparator<int[]> comparator = Arrays::compare;

        // Initialize 12 treesets: one for each lowest note pitch class
        for (int i = 0; i < 12; i++) {
            unique_sons_by_lowest_pitch.add(new TreeSet<>(comparator));
}           
        // Populate the sets with the interval contents of the vertical sonorities
        for (int i = 0; i < all_sons.length; i++) {
            int p_class = all_sons[i][0] % 12;
            if (p_class != -1)
                unique_sons_by_lowest_pitch.get(p_class).add(
                    Arrays.copyOfRange(all_sons[i], 1, all_sons[i].length));
        }

        // Copy to integer array
        int[][][] result = new int[12][][];

        for (int i = 0; i < result.length; i++){
            result[i] = unique_sons_by_lowest_pitch.get(i).toArray(new int[0][]);
        }
        return result;
    }

    /**
     * Create a histogram for the prevalence of each unique sonority separated by lowest note.
     * The histogram is weighted by the duration of each sonority.
     * 
     * @param all_sonorities                All sonorities
     * @param unique_sonorities             All unique interval combinations in all_sonorities
     * @param NUMBER_OF_UNIQUE_SONORITIES   The number of unique interval combinations
     * @return                              A weighted histogram of the prevalence of the unique sonorities
     */
    private double[][] initializeHistogramByLowestNote(
            int[][] all_sonorities,
            int[][][] unique_sons_by_lowest_note) {

        int NUMBER_OF_PITCH_CLASSES = unique_sons_by_lowest_note.length;

        double[][] histogram = new double[NUMBER_OF_PITCH_CLASSES][];
        if (sonority_durations.isEmpty()) return histogram;

        // Iterate through lowest note pitch classes
        for (int k = 0; k < NUMBER_OF_PITCH_CLASSES; k++){
            histogram[k] = new double[unique_sons_by_lowest_note[k].length];
            // Iterate through unique sonorities with the current lowest note pitch class
            for (int i = 0; i < unique_sons_by_lowest_note[k].length; i++){
                // Iterate through all sonorities
                for (int j= 0; j < all_sonorities.length; j++){
                    if (all_sonorities[j][0] % 12 == k) // if lowest note matches
                        // System.out.println("son= " + Arrays.toString(unique_sons_by_lowest_note[k][i]) + " | all_son = " + Arrays.toString(Arrays.copyOfRange(all_sonorities[j], 1, n_vson)) + " ==> " + (Arrays.equals(unique_sons_by_lowest_note[k][i], Arrays.copyOfRange(all_sonorities[j], 1, n_vson))));
                        // Check if the intervals in unique_sonorities match those from sonorities
                        if (Arrays.equals(unique_sons_by_lowest_note[k][i],
                            Arrays.copyOfRange(all_sonorities[j], 1, n_vson))){
                                // Scale by duration
                                histogram[k][i] += sonority_durations.get(j);
                        }
                }
            }
        }
        // normalize for every lowest note to allow for easy comparison
        for (int i = 0; i < histogram.length; i++)
            histogram[i] = MathAndStatsMethods.normalize(histogram[i]);
        return histogram;
    }

    public HashMap<int[][], Integer> intializeTransitionHistogram(int[][] all_sons) {
        HashMap<int[][], Integer> trans_hist = new HashMap<>();

        for (int i = 1; i < all_sons.length; i++) {
            int[][] trans = {all_sons[i-1], all_sons[i]};

            boolean in_map = false;
            
            // add 1 to count if the transition is already in the histogram
            for (int[][] key: trans_hist.keySet())
                if (Arrays.deepEquals(key, trans)) {
                    trans_hist.put(key, trans_hist.get(key) + 1);
                    in_map = true;
                    break;
                }

            // Create new key value pair if needed
            if (!in_map) trans_hist.put(trans, 1);
        }

        return trans_hist;
    }


    /******** Functions required for vertical sonority features ********/

    public static boolean containsAllOf(int[] sonority, int[] required_intervals) {
        // Ids for sonority and required intervals arrays
        int son_id = 0;
        int req_id = 0;

        // Loop through sonority & required_intervals to see if all required intervals
        // are in the sonority. Can be done in one loop, because both are required to be sorted.
        while (son_id < sonority.length) {
            int current = sonority[son_id];
            int required = required_intervals[req_id];

            // If current is -1, every interval in the sonority has been checked
            if (current == -1) return false;

            // If required interval is present, start checking for the next one
            if (current == required) {
                req_id++;
            }

            // If current is larger than the required interval, this means that the required
            // interval was not present and therefore containsAllOf is false.
            else if (current > required) return false;

            // If all required intervals were found, return true
            if (req_id == required_intervals.length){
                return true;
            }
            
            son_id++;
        }

        // If loop is exited without all required intervals being found, return false.
        return false;
    }

    public static boolean containsAnyOf(int[] sonority, int[] desired_intervals) {
        // Ids for sonority and required intervals arrays
        int son_id = 0;
        int des_id = 0;

        // Loop through sonority & desired_intervals to see if any of the desired intervals
        // are in the sonority. Can be done in one loop, because both are required to be sorted.
        while (son_id < sonority.length && des_id < desired_intervals.length) {
            int current = sonority[son_id];
            int desired = desired_intervals[des_id];

            // If current is -1, everything has been checked
            if (current == -1) return false;

            // If desired interval is present, return true
            if (current == desired) return true;

            // If current is larger than the desired interval, this means that the desired
            // interval was not present and the next one should be checked instead
            if (current > desired) {
                des_id++;
            }
            // If it isn't, check the next interval in the sonority
            else son_id++;
        }

        // If loop is exited without all required intervals being found, return false.
        return false;
    }

    public static boolean containsOnly(int[] sonority, int[] allowed_intervals) {
        // Ids for sonority and required intervals arrays
        int son_id = 0;
        int alwd_id = 0;

        // Loop through sonority & required_intervals to see if all required intervals
        // are in the sonority. Can be done in one loop, because both are required to be sorted.
        while (son_id < sonority.length) {
            int current = sonority[son_id];
            int allowed = allowed_intervals[alwd_id];

            // If current is -1, every interval in the sonority has been checked
            if (current == -1) return true;

            // If current is allowed, check next one
            if (current == allowed) {
                son_id++;
                // No duplicates, so no reason to recheck the same allowed interval
                alwd_id++;
            }

            // If current is larger than the allowed interval, this means that the allowed
            // interval was not present and the next one should be checked instead.
            else if (current > allowed) {
                alwd_id++;
            }

            // If allowed is larger than current, current was not in the allowed intervals
            else if (allowed > current) {
                return false;
            }

            // If all allowed intervals were checked
            if (alwd_id == allowed_intervals.length) {
                if((son_id < sonority.length - 1 && sonority[son_id + 1] == -1)
                    || son_id == sonority.length - 1)
                    return true; // returns true if all sonority intervals were checked
                return false; // returns false if unchecked intervals remain
            }
        }

        // If loop is exited because all intervals were allowed, return true
        return true;
    }


    /******** Functions required for triad features ********/

    public static boolean isTriad(int[] sonority, boolean is_chromatic) {   
        return getTriadData(sonority, is_chromatic).inversion != triad_inversion.no_triad;
    }

    public static triad_type getTriadType(int[] sonority, boolean is_chromatic) {
        return getTriadData(sonority, is_chromatic).type;
    }

    public static triad_inversion getTriadInversion(int[] sonority, boolean is_chromatic) {
        return getTriadData(sonority, is_chromatic).inversion;
    }

    public static TriadData getTriadData(int[] sonority, boolean is_chromatic) {
        if (is_chromatic) {
            // root position minor
            if (containsAllOf(sonority, new int[]{3, 7}) &&
                containsOnly(sonority, new int[]{3, 7, 12}))
                return new TriadData(triad_type.minor, triad_inversion.root);
            // root position major
            else if (containsAllOf(sonority, new int[]{4, 7}) &&
                containsOnly(sonority, new int[]{4, 7, 12}))
                return new TriadData(triad_type.major, triad_inversion.root);
            // first inversion minor
            else if (containsAllOf(sonority, new int[]{4, 9}) &&
                containsOnly(sonority, new int[]{4, 9, 12}))
                return new TriadData(triad_type.minor, triad_inversion.first);
            // first inversion major
            else if (containsAllOf(sonority, new int[]{3, 8}) &&
                containsOnly(sonority, new int[]{3, 8, 12}))
                return new TriadData(triad_type.major, triad_inversion.first);
            // second inversion minor
            else if (containsAllOf(sonority, new int[]{5, 9}) &&
                containsOnly(sonority, new int[]{5, 9, 12}))
                return new TriadData(triad_type.minor, triad_inversion.second);
            // second inversion major
            else if (containsAllOf(sonority, new int[]{5, 8}) &&
                containsOnly(sonority, new int[]{5, 8, 12})) 
                return new TriadData(triad_type.major, triad_inversion.second);
            else return new TriadData(triad_type.none, triad_inversion.no_triad);
        }
        else { // diatonic
            // root position
            if (containsAllOf(sonority, new int[]{3, 5}) &&
                containsOnly(sonority, new int[]{3, 5, 8}))
                return new TriadData(triad_type.none, triad_inversion.root);
            // first inversion
            else if (containsAllOf(sonority, new int[]{3, 6}) &&
                containsOnly(sonority, new int[]{3, 6, 8}))
                return new TriadData(triad_type.none, triad_inversion.first);
            // second inversion
            else if (containsAllOf(sonority, new int[]{4, 6}) &&
                containsOnly(sonority, new int[]{4, 6, 8}))
                return new TriadData(triad_type.none, triad_inversion.second);
            else return new TriadData(triad_type.none, triad_inversion.no_triad);
        }
    }


    /******** Functions required for tetrad features ********/

    public static boolean isTetrad(int[] sonority, boolean is_chromatic) {   
        return getTetradData(sonority, is_chromatic).inversion != tetrad_inversion.no_tetrad;
    }

    public static tetrad_type getTetradType(int[] sonority, boolean is_chromatic) {
        return getTetradData(sonority, is_chromatic).type;
    }

    public static tetrad_inversion getTetradInversion(int[] sonority, boolean is_chromatic) {
        return getTetradData(sonority, is_chromatic).inversion;
    }

    public static TetradData getTetradData(int[] sonority, boolean is_chromatic) {
        if (is_chromatic) {
            int[][] chromatic_tetrad_intervals = {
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

            // Diminished Seventh treated separately due to its inversion not being enharmonically distinct
            if (containsAllOf(sonority, new int[]{3, 6, 9}) &&
                containsOnly(sonority, new int[]{3, 6, 9, 12}))
                return new TetradData(tetrad_type.diminished_seventh, tetrad_inversion.diminished_seventh);
            else {
                for (int i = 0; i < chromatic_tetrad_intervals.length; i++) {
                    if (containsAllOf(sonority, chromatic_tetrad_intervals[i]) && 
                        containsOnly(sonority, IntStream.concat(Arrays.stream(chromatic_tetrad_intervals[i]),
                                                IntStream.of(12)).toArray()))
                        return new TetradData(tetrad_type.values()[i % 6],
                            tetrad_inversion.values()[i / 6]);
                }
            }
            return new TetradData(tetrad_type.none, tetrad_inversion.no_tetrad);
        }
        else { // diatonic

            int[][] diatonic_tetrad_intervals = {
                {3, 5, 7}, // root position
                {3, 5, 6}, // first inversion
                {3, 4, 6}, // second inversion
                {2, 4, 6}  // third inversion
            };


            for (int i = 0; i < diatonic_tetrad_intervals.length; i++) {
                if (containsAllOf(sonority, diatonic_tetrad_intervals[i]) && 
                    containsOnly(sonority, IntStream.concat(Arrays.stream(diatonic_tetrad_intervals[i]),
                                            IntStream.of(8)).toArray()))
                    return new TetradData(tetrad_type.none, tetrad_inversion.values()[i]);
            }
            return new TetradData(tetrad_type.none, tetrad_inversion.no_tetrad);
        }
    }
}
