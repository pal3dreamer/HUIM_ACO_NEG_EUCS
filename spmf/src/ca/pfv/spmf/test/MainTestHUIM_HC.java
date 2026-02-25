package ca.pfv.spmf.test;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URL;

import ca.pfv.spmf.algorithms.frequentpatterns.HUIM_SA_HC.AlgoHUIMHC;


/**
 * Example of how to use the HUIM-HC algorithm 
 * from the source code.
 */
public class MainTestHUIM_HC {

	public static void main(String [] arg) throws IOException{
		
		// Check if the correct number of arguments is provided
        if (arg.length != 3) {
            System.out.println("Usage: java MainTestHUIM_SA <input_file_path> <output_file_path> <min_utility>");
            return; // Exit if incorrect arguments
        }

        // Get parameters from command line
        String input = arg[0];
        String output = arg[1];
        int min_utility = 0;

        // Try to parse the minimum utility, handle potential errors
        try {
            min_utility = Integer.parseInt(arg[2]);
        } catch (NumberFormatException e) {
            System.err.println("Error: The third argument (min_utility) must be an integer.");
            return;
        }
		
		// Applying the huim_bpso algorithm
		AlgoHUIMHC huim_hc = new AlgoHUIMHC();
		huim_hc.runAlgorithm(input, output, min_utility);
		huim_hc.printStats();

	}

	public static String fileToPath(String filename) throws UnsupportedEncodingException{
		URL url = MainTestHUIM_HC.class.getResource(filename);
		 return java.net.URLDecoder.decode(url.getPath(),"UTF-8");
	}
}
