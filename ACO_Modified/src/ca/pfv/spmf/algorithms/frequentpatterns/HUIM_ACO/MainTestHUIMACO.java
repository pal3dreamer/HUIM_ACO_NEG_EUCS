package ca.pfv.spmf.algorithms.frequentpatterns.HUIM_ACO;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URL;

import ca.pfv.spmf.algorithms.frequentpatterns.HUIM_BPSO.AlgoHUIM_BPSO;
import ca.pfv.spmf.test.MainTestHUIM_BPSO;

public class MainTestHUIMACO {

public static void main(String[] args) throws IOException {
String input = "debug.txt";
String output = ".//output.txt";
		



		int min_utility = 0;	

		if (args.length > 0) {

    // If the user provides the input file path
    if (args.length >= 1) {
        input = args[0];
    }

    // If the user provides the min_utility
    if (args.length >= 2) {
        try {
            min_utility = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            System.err.println("Second argument (min_utility) must be an integer. Using default: " + min_utility);
        }
        System.out.println("Running HUIM-ACO with min_utility: " + min_utility);
    }
	


		// Applying the algorithm
		AlgoHUIMACO algorithm = new AlgoHUIMACO();
		Data data = new Data();
		algorithm.runAlgorithm(input, output, min_utility, data);
		algorithm.printStats();

	}

	}



	public static String fileToPath(String filename) throws UnsupportedEncodingException {
		URL url = MainTestHUIM_BPSO.class.getResource(filename);
		return java.net.URLDecoder.decode(url.getPath(), "UTF-8");
	}


}

