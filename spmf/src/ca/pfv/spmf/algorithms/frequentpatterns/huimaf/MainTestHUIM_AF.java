package ca.pfv.spmf.algorithms.frequentpatterns.huimaf;


import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URL;

/**
 * Example of how to use the HUIM-AF algorithm 
 * from the source code.
 */
public class MainTestHUIM_AF {

    public static void main(String[] arg) throws IOException {

        // 👨‍💻 Check if the correct number of arguments is provided
        if (arg.length != 3) {
            System.out.println("Usage: java -jar spmf.jar run HUIM-AF <input_file> <output_file> <min_utility>");
            System.out.println("Example: java -jar spmf.jar run HUIM-AF DB_Utility.txt output.txt 40");
            return; // Exit if arguments are incorrect
        }

        // Input file path from the first command-line argument
        String input = arg[0];

        // Output file path from the second command-line argument
        String output = arg[1];

        // Minimum utility threshold from the third command-line argument
        int min_utility = Integer.parseInt(arg[2]);

        // Create the algorithm instance
        AlgoHUIM_AF huim_fish = new AlgoHUIM_AF();

        // Run the algorithm with the provided parameters
        huim_fish.runAlgorithm(input, output, min_utility);

        // Print statistics about the execution
        huim_fish.printStats();
    }


	public static String fileToPath(String filename) throws UnsupportedEncodingException{
		URL url = MainTestHUIM_AF.class.getResource(filename);
		return java.net.URLDecoder.decode(url.getPath(),"UTF-8");
	}
}
